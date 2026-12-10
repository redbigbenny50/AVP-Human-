package com.human.common.gameplay.block.tank;

import com.human.common.gameplay.fluid.FluidContent;
import com.human.common.gameplay.fluid.FluidEndpoint;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * One block of a multiblock fluid tank. The controller (bottom corner, lowest x and z) holds the fluid, size and
 * windows setting; other blocks store their offset to it and forward. Nothing ticks: {@link FluidTankFormation}
 * re-forms the tank on place or break. Top takes fluid in and bottom gives it out by default (changeable per block);
 * sides go both ways and the pipe's flange decides.
 */
public class FluidTankBlockEntity extends BlockEntity implements FluidEndpoint, com.human.common.gameplay.ship.ShipMoveAware, com.blib.api.common.block.v1.StructurePlacedBlockEntity, com.human.common.gameplay.worldgen.structure.StructureReforms.Reformable {

    private static final String NBT_OFFSET = "controllerOffset";

    private static final String NBT_WIDTH = "width";

    private static final String NBT_HEIGHT = "height";

    private static final String NBT_WINDOWS = "windows";

    private static final String NBT_FLUID = "fluid";

    private static final String NBT_AMOUNT = "amount";

    private static final String NBT_PIPES = "pipes";

    private static final String NBT_TOP_PORT = "topPort";

    private static final String NBT_BOTTOM_PORT = "bottomPort";

    /** A top or bottom port's setting: fluid in only, out only, or both ways. */
    public static final byte PORT_IN = 1;

    public static final byte PORT_OUT = 2;

    public static final byte PORT_BOTH = 3;

    /** From this block to its controller. Zero on the controller itself - and on a block that is in no tank yet. */
    private BlockPos controllerOffset = BlockPos.ZERO;

    // Controller only.
    private int width;

    private int height;

    private boolean windows = true;

    private FluidContent content = FluidContent.EMPTY;

    private int lastSignal = -1;

    /**
     * Bit per direction (3D data value): a pipe is attached to that face, so a VALVE is drawn there. Recomputed only
     * when a neighbour changes or the block is placed - never per tick - and synced so the client can draw it.
     */
    private byte pipes;

    /**
     * This block's own top and bottom port settings: top in-only and bottom out-only by default, stepped through in,
     * out and both by a bare-hand click ({@link #cyclePort}). Kept per block, not in the controller, so it survives
     * re-forming.
     */
    private byte topPort = PORT_IN;

    private byte bottomPort = PORT_OUT;

    public FluidTankBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.FLUID_TANK.get(), pos, state);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Tank membership
    // ------------------------------------------------------------------------------------------------------------

    public boolean isController() {
        return controllerOffset.equals(BlockPos.ZERO) && width > 0;
    }

    /** Whether this block belongs to a formed tank. */
    public boolean hasTank() {
        return !controllerOffset.equals(BlockPos.ZERO) || width > 0;
    }

    public BlockPos getControllerPos() {
        return worldPosition.offset(controllerOffset);
    }

    /** The controller, or null if the tank is not formed or its controller is not loaded. */
    public @Nullable FluidTankBlockEntity controller() {
        if (isController()) {
            return this;
        }

        if (level == null || controllerOffset.equals(BlockPos.ZERO)) {
            return null;
        }

        // A tank can span chunks. With the controller's chunk unloaded this block simply has no tank for now; the
        // lookup
        // must not load that chunk.
        var controllerPos = getControllerPos();

        if (!level.isLoaded(controllerPos)) {
            return null;
        }

        return level.getBlockEntity(controllerPos) instanceof FluidTankBlockEntity tank && tank.isController() ? tank : null;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean hasWindows() {
        return windows;
    }

    /** Called by {@link FluidTankFormation} only. */
    void setMember(BlockPos controller) {
        structureReform = false;
        controllerOffset = controller.subtract(worldPosition);
        width = 0;
        height = 0;
        content = FluidContent.EMPTY;
        unreadFluid = null;
        lastSignal = -1;
        setChanged();
    }

    /** Called by {@link FluidTankFormation} only. */
    void setController(int width, int height, FluidContent content, boolean windows) {
        this.structureReform = false;
        this.controllerOffset = BlockPos.ZERO;
        this.width = width;
        this.height = height;
        this.windows = windows;
        this.content = clamp(content, width, height);
        this.lastSignal = -1;
        setChanged();
    }

    /** Called by {@link FluidTankFormation} only - the tank-wide windows switch lives on the controller. */
    void setWindows(boolean windows) {
        this.windows = windows;
        setChanged();
        sync();
    }

    private static FluidContent clamp(FluidContent content, int width, int height) {
        var capacity = capacityOf(width, height);

        return content.isEmpty() ? FluidContent.EMPTY : content.withAmount(Math.min(content.amount(), capacity));
    }

    public static int capacityOf(int width, int height) {
        return width * width * height * FluidTankRules.MB_PER_BLOCK;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Ports
    // ------------------------------------------------------------------------------------------------------------

    public boolean hasPipe(Direction side) {
        return (pipes & (1 << side.get3DDataValue())) != 0;
    }

    /** Whether any valve is drawn on this block - lets the renderer skip the block at once. */
    public boolean hasAnyPipe() {
        return pipes != 0;
    }

    /**
     * Moved with a ship. The whole tank moved, so the offset still points at the controller, unless the batch was
     * turned, when the offset turns too.
     */
    @Override
    public void onShipMove(com.human.common.gameplay.ship.ShipMove move) {
        if (move.rotated() && !controllerOffset.equals(BlockPos.ZERO)) {
            controllerOffset = move.rotateOffset(controllerOffset);
            setChanged();
        }
    }

    /**
     * After the whole batch: a turned tank's controller is no longer on the expected corner, so it re-forms (fluid
     * shared by volume, nothing spilled), and every block re-checks its valves.
     */
    @Override
    public void afterShipMove(com.human.common.gameplay.ship.ShipMove move) {
        if (move.rotated() && isController()) {
            FluidTankFormation.onPlaced(move.level(), worldPosition, getBlockState().getBlock());
        }

        if (level != null && level.getBlockEntity(worldPosition) == this) {
            refreshPipes();
        }
    }

    /**
     * Placed by a turned or mirrored structure: the controller offset and pipe faces turn with it. A tank wider than
     * one block is then re-formed once all of it is loaded, like a turned ship (see {@link #structureReform}).
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        if (!com.human.common.gameplay.worldgen.structure.StructurePlacement.turns(mirror, rotation)) {
            return;
        }

        controllerOffset = com.human.common.gameplay.worldgen.structure.StructurePlacement.turnOffset(controllerOffset, mirror, rotation);
        pipes = com.human.common.gameplay.worldgen.structure.StructurePlacement.turnBits(pipes, mirror, rotation);

        if (width > 1 || controllerOffset.getX() != 0 || controllerOffset.getZ() != 0) {
            structureReform = true;

            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                com.human.common.gameplay.worldgen.structure.StructureReforms.queue(serverLevel, worldPosition);
            }
        }

        setChanged();
    }

    /** Waiting to be re-formed after a turned structure placed it. Saved, so a restart cannot lose it. */
    private boolean structureReform;

    private static final String NBT_STRUCTURE_REFORM = "structureReform";

    @Override
    public void setLevel(net.minecraft.world.level.@NotNull Level level) {
        super.setLevel(level);
        com.human.common.gameplay.worldgen.structure.StructureReforms.joined(this, level, worldPosition);
    }

    /** A wide tank's controller checks itself when it loads, in case something turned it. */
    @Override
    public boolean checkOnJoin() {
        return isController() && width > 1;
    }

    /** Every block of the box from this controller is a tank block run by this controller. */
    @Override
    public boolean formedCorrectly(net.minecraft.server.level.ServerLevel level) {
        for (var dy = 0; dy < height; dy++) {
            for (var dx = 0; dx < width; dx++) {
                for (var dz = 0; dz < width; dz++) {
                    var pos = worldPosition.offset(dx, dy, dz);

                    if (
                        !(level.getBlockEntity(pos) instanceof FluidTankBlockEntity tank) || !tank.getControllerPos().equals(worldPosition)
                    ) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    @Override
    public boolean structureReformPending() {
        return structureReform;
    }

    @Override
    public int structureReformReach() {
        return FluidTankRules.REFORM_REACH_XZ;
    }

    @Override
    public void structureReform(net.minecraft.server.level.ServerLevel level) {
        structureReform = false;
        setChanged();
        FluidTankFormation.onPlaced(level, worldPosition, getBlockState().getBlock());
    }

    /**
     * Re-checks which faces have a pipe attached (a neighbour that carries fluid towards it and is not a tank block).
     * Called on placement and neighbour changes; syncs only if something changed.
     */
    public void refreshPipes() {
        if (level == null || level.isClientSide) {
            return;
        }

        byte found = 0;

        for (var direction : Direction.values()) {
            var neighbour = worldPosition.relative(direction);

            if (level.getBlockState(neighbour).getBlock() instanceof FluidTankBlock) {
                continue;
            }

            if (com.human.common.gameplay.fluid.FluidConnections.isConnected(level, worldPosition, direction)) {
                found |= (byte) (1 << direction.get3DDataValue());
            }
        }

        if (found != pipes) {
            pipes = found;
            setChanged();
            sync();
        }
    }

    /**
     * Sides allow both ways and the attached pipe's flange picks (AUTO/BOTH both, INPUT in, EXTRACT out, OFF nothing;
     * see PipeBlockEntity.effective). The top and bottom use their own setting ({@link #port}).
     */
    @Override
    public boolean canFill(@Nullable Direction side) {
        return (port(side) & PORT_IN) != 0;
    }

    @Override
    public boolean canDrain(@Nullable Direction side) {
        return (port(side) & PORT_OUT) != 0;
    }

    /** What this face lets through: the top's or bottom's own setting, and both ways for a side (or no side). */
    public byte port(@Nullable Direction side) {
        if (side == Direction.UP) {
            return topPort;
        }

        return side == Direction.DOWN ? bottomPort : PORT_BOTH;
    }

    /**
     * Steps this block's top or bottom port to its next setting - in, out, both, and round again - and returns the new
     * one. The blocks beside it are told, so another mod's pipe looks at the port again. A side has no setting.
     */
    public byte cyclePort(Direction face) {
        if (!face.getAxis().isVertical()) {
            return PORT_BOTH;
        }

        var next = switch (port(face)) {
            case PORT_IN -> PORT_OUT;
            case PORT_OUT -> PORT_BOTH;
            default -> PORT_IN;
        };

        if (face == Direction.UP) {
            topPort = next;
        } else {
            bottomPort = next;
        }

        setChanged();
        sync();

        if (level != null && !level.isClientSide) {
            level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
        }

        return next;
    }

    // ------------------------------------------------------------------------------------------------------------
    // FluidEndpoint - members forward to the controller
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public FluidContent getContent() {
        var controller = controller();

        return controller == null ? FluidContent.EMPTY : controller.content;
    }

    @Override
    public int getCapacity() {
        var controller = controller();

        return controller == null ? 0 : capacityOf(controller.width, controller.height);
    }

    @Override
    public int insert(Fluid fluid, int maxAmount, boolean simulate) {
        var controller = controller();

        if (controller == null || maxAmount <= 0 || fluid == null || !controller.content.accepts(fluid)) {
            return 0;
        }

        var accepted = Math.min(maxAmount, controller.getCapacity() - controller.content.amount());

        if (accepted > 0 && !simulate) {
            controller.content = FluidContent.of(fluid, controller.content.amount() + accepted);
            controller.notifyContentChanged();
        }

        return Math.max(0, accepted);
    }

    @Override
    public int extract(@Nullable Fluid fluid, int maxAmount, boolean simulate) {
        var controller = controller();

        if (
            controller == null || maxAmount <= 0 || controller.content.isEmpty()
                || fluid != null && !controller.content.fluid().isSame(fluid)
        ) {
            return 0;
        }

        var taken = Math.min(maxAmount, controller.content.amount());

        if (!simulate) {
            controller.content = controller.content.withAmount(controller.content.amount() - taken);
            controller.notifyContentChanged();
        }

        return taken;
    }

    @Override
    public void setContentSilently(FluidContent newContent) {
        var controller = controller();

        if (controller != null) {
            controller.content = newContent.isEmpty() ? FluidContent.EMPTY : newContent;
        }
    }

    /**
     * Saves and syncs the controller. Comparators are told only when the 0-15 signal changes, so a pipe filling every
     * tick does not update the neighbours of all 800 blocks of a big tank.
     */
    @Override
    public void notifyContentChanged() {
        var controller = controller();

        if (controller == null) {
            return;
        }

        controller.setChanged();

        // Sent once at the end of the tick, with the tick's final amount: several fills and drains in one tick (pipes
        // on more than one port) each sent the whole block entity. The client still sees every tick's exact amount.
        if (controller.level != null && !controller.level.isClientSide) {
            PENDING_SYNC.add(controller);
        } else {
            controller.sync();
        }

        var signal = controller.signal();

        if (signal != controller.lastSignal && controller.level != null && !controller.level.isClientSide) {
            controller.lastSignal = signal;
            FluidTankFormation.updateComparators(controller.level, controller.worldPosition, controller.width, controller.height);
        }
    }

    /** Comparator strength 0-15 from the fill level - 1 as soon as there is anything inside. */
    public int signal() {
        var controller = controller();

        if (controller == null || controller.content.isEmpty()) {
            return 0;
        }

        var capacity = capacityOf(controller.width, controller.height);

        return capacity <= 0 ? 0 : Math.max(1, (int) ((long) controller.content.amount() * 15L / capacity));
    }

    private static byte readPort(CompoundTag tag, String key, byte fallback) {
        var read = tag.contains(key) ? tag.getByte(key) : fallback;
        return read >= PORT_IN && read <= PORT_BOTH ? read : fallback;
    }

    /** Controllers whose content changed this tick; synced by {@link #flushSyncs}. Server thread. */
    private static final java.util.Set<FluidTankBlockEntity> PENDING_SYNC =
        java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    /** End of a level's tick: syncs that level's changed tanks once each. */
    public static void flushSyncs(net.minecraft.world.level.Level level) {
        if (PENDING_SYNC.isEmpty() || level.isClientSide) {
            return;
        }

        var iterator = PENDING_SYNC.iterator();

        while (iterator.hasNext()) {
            var tank = iterator.next();

            if (tank.level != level) {
                continue;
            }

            iterator.remove();

            if (!tank.isRemoved()) {
                tank.sync();
            }
        }
    }

    /** Server stop. */
    public static void clearPendingSyncs() {
        PENDING_SYNC.clear();
    }

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Save / sync
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        tag.putIntArray(NBT_OFFSET, new int[] { controllerOffset.getX(), controllerOffset.getY(), controllerOffset.getZ() });
        tag.putByte(NBT_PIPES, pipes);

        if (structureReform) {
            tag.putBoolean(NBT_STRUCTURE_REFORM, true);
        }

        // Only a changed port is written; a tank from before ports could be changed reads back as the defaults.
        if (topPort != PORT_IN) {
            tag.putByte(NBT_TOP_PORT, topPort);
        }

        if (bottomPort != PORT_OUT) {
            tag.putByte(NBT_BOTTOM_PORT, bottomPort);
        }

        if (width > 0) {
            tag.putInt(NBT_WIDTH, width);
            tag.putInt(NBT_HEIGHT, height);
            tag.putBoolean(NBT_WINDOWS, windows);

            if (!content.isEmpty()) {
                tag.putString(NBT_FLUID, BuiltInRegistries.FLUID.getKey(content.fluid()).toString());
                tag.putInt(NBT_AMOUNT, content.amount());
            }

            com.human.common.gameplay.fluid.UnreadFluid.writeBack(tag, unreadFluid, content.isEmpty());
        }
    }

    /** A saved liquid whose mod is not installed, kept until the tank is used (see UnreadFluid). */
    private @org.jetbrains.annotations.Nullable CompoundTag unreadFluid;

    /** For {@link FluidTankFormation}: carried to the new controller when the tank re-forms. */
    @org.jetbrains.annotations.Nullable
    CompoundTag unreadFluid() {
        return unreadFluid;
    }

    /** For {@link FluidTankFormation} only. */
    void setUnreadFluid(@org.jetbrains.annotations.Nullable CompoundTag unreadFluid) {
        this.unreadFluid = unreadFluid;
        setChanged();
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);

        var wasController = isController();
        var oldWidth = width;
        var oldHeight = height;

        var offset = tag.getIntArray(NBT_OFFSET);

        controllerOffset = offset.length == 3 ? new BlockPos(offset[0], offset[1], offset[2]) : BlockPos.ZERO;
        pipes = tag.getByte(NBT_PIPES);
        structureReform = tag.getBoolean(NBT_STRUCTURE_REFORM);
        topPort = readPort(tag, NBT_TOP_PORT, PORT_IN);
        bottomPort = readPort(tag, NBT_BOTTOM_PORT, PORT_OUT);
        width = Math.max(0, Math.min(FluidTankRules.MAX_WIDTH, tag.getInt(NBT_WIDTH)));
        height = Math.max(0, Math.min(FluidTankRules.MAX_HEIGHT, tag.getInt(NBT_HEIGHT)));
        windows = !tag.contains(NBT_WINDOWS) || tag.getBoolean(NBT_WINDOWS);

        var id = ResourceLocation.tryParse(tag.getString(NBT_FLUID));
        unreadFluid = width > 0 ? com.human.common.gameplay.fluid.UnreadFluid.keep(tag, NBT_FLUID, NBT_AMOUNT) : null;

        // A fluid whose mod was removed loads as empty rather than failing, and is kept (unreadFluid).
        content = id == null || width <= 0
            ? FluidContent.EMPTY
            : clamp(FluidContent.of(BuiltInRegistries.FLUID.get(id), tag.getInt(NBT_AMOUNT)), width, height);

        // Client: whether this block draws the fluid off-screen is decided when its section is rebuilt, and controller
        // changes do not always change its look, so request that rebuild.
        if (level != null && level.isClientSide && (wasController != isController() || oldWidth != width || oldHeight != height)) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }

        // Data replaced in a live world (WorldEdit, a command): check the tank once its chunks load.
        if (level != null) {
            com.human.common.gameplay.worldgen.structure.StructureReforms.joined(this, level, worldPosition);
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
