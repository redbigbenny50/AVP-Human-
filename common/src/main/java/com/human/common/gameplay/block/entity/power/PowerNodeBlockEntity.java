package com.human.common.gameplay.block.entity.power;

import com.human.common.gameplay.power.PowerNode;
import com.human.common.gameplay.power.PowerPorts;
import com.human.common.gameplay.power.PowerSystem;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class PowerNodeBlockEntity extends BlockEntity implements com.human.common.gameplay.ship.ShipMoveAware, com.human.common.gameplay.power.PowerFaces, com.blib.api.common.block.v1.StructurePlacedBlockEntity {

    private boolean hasInitialized = false;

    private final PowerNode powerNode;

    private final PowerPorts ports = new PowerPorts();

    public PowerNodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);

        // TODO: Remove this, this is bad practice.
        if (!(this instanceof PowerNode node)) {
            throw new IllegalStateException("Child of PowerNodeBlockEntity must be instance of PowerNode!");
        }

        this.powerNode = node;
    }

    public void serverTick(Level level, BlockPos blockPos, BlockState blockState) {
        if (!hasInitialized() && level != null && !level.isClientSide) {
            setHasInitialized(true);

            var serverLevel = (ServerLevel) level;

            // One call: linkOnLoad discovers a network only for the first node that wakes on it; every later node is a
            // map lookup.
            PowerSystem.get(serverLevel).linkOnLoad(serverLevel, blockPos, powerNode);
        }
    }

    /** The breaker state of this node's six faces. Never null. */
    public PowerPorts getPorts() {
        return ports;
    }

    /**
     * Whether this face can ever carry power, regardless of its breaker. Machines take power at the back only, batteries
     * on every face but the front; the default is every face. A fixed property, not saved, so
     * {@link #setPortClosed} refuses a face that can never connect.
     */
    public boolean canConnectOn(Direction direction) {
        return true;
    }

    /**
     * Whether this block joins the power block {@code neighbour} on {@code direction} directly, block to block, even
     * through a face that takes no cable. Both must agree. Off by default; solar panels join each other so one cable
     * collects a whole array.
     */
    public boolean joinsNeighbour(Direction direction, PowerNodeBlockEntity neighbour) {
        return false;
    }

    /**
     * Whether power can cross this face right now: it can carry power at all and its breaker is open. Every connection
     * path asks this: the grid walk, placement and the cable's arms.
     */
    @Override
    public boolean isFaceConnectable(Direction direction) {
        return direction != null && canConnectOn(direction) && ports.isOpen(direction);
    }

    /**
     * Opens or closes a face and re-forms the networks around it, through the same queued split block removal uses.
     *
     * @return true when the breaker actually changed
     */
    public boolean setPortClosed(Direction direction, boolean closed) {
        // A face that can never carry power has no breaker to change.
        if (direction == null || !canConnectOn(direction) || !ports.setClosed(direction, closed)) {
            return false;
        }

        setChanged();

        if (level instanceof ServerLevel serverLevel) {
            PowerSystem.get(serverLevel).queueSplit(worldPosition);
            // Push the new port state to everyone watching, not just to disk.
            serverLevel.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            refreshCableOn(serverLevel, direction);
        }

        return true;
    }

    /**
     * A breaker change doesn't reshape the touching cable by itself: {@code sendBlockUpdated} only resyncs this block,
     * and a cable re-evaluates its arms only from {@code updateShape}. Without this it would keep an arm into a closed
     * port, or none into a reopened one.
     */
    private void refreshCableOn(ServerLevel serverLevel, Direction direction) {
        var neighbourPos = worldPosition.relative(direction);
        var neighbourState = serverLevel.getBlockState(neighbourPos);

        if (!(neighbourState.getBlock() instanceof com.human.common.gameplay.block.power.CableBlock)) {
            return;
        }

        var reshaped = neighbourState.updateShape(
            direction.getOpposite(),
            getBlockState(),
            serverLevel,
            neighbourPos,
            worldPosition
        );

        if (reshaped != neighbourState) {
            serverLevel.setBlock(neighbourPos, reshaped, net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        ports.save(tag);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        ports.load(tag);
    }

    /**
     * Sends the whole tag to clients on load and on every update; block entity data isn't synced by default, and the
     * battery screen and wiring tool readout need port and mode state client-side.
     */
    @Override
    public @Nullable net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }

    /**
     * Breaking a power block keeps what is in it, for every power machine. A machine with an internal charge overrides
     * {@link #getStoredEnergyForDrop()} and {@link #setStoredEnergyFromDrop(long)}. The block's loot table must still
     * copy the components: use the power-storage table, since dropSelf and the nameable table discard them.
     */
    protected long getStoredEnergyForDrop() {
        return 0L;
    }

    protected void setStoredEnergyFromDrop(long stored) {
        // Machines with no internal buffer have nothing to restore.
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);

        var stored = getStoredEnergyForDrop();

        // Zero is written as absent, so an empty machine still stacks and carries no tooltip clutter.
        if (stored > 0L) {
            components.set(HumanDataComponents.STORED_POWER.get(), stored);
        }

        // Keep the breaker layout so rebuilding a wired room isn't tedious, but only when a breaker is actually closed:
        // writing an all-open list stopped broken machines stacking with new ones.
        var closedPorts = ports.toNames();

        if (!closedPorts.isEmpty()) {
            components.set(HumanDataComponents.POWER_PORTS.get(), closedPorts);
        }
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.@NotNull DataComponentInput componentInput) {
        super.applyImplicitComponents(componentInput);

        var stored = componentInput.get(HumanDataComponents.STORED_POWER.get());

        if (stored != null) {
            setStoredEnergyFromDrop(Math.max(0L, stored));
        }

        var portNames = componentInput.get(HumanDataComponents.POWER_PORTS.get());

        if (portNames != null) {
            ports.fromNames(portNames);
        }
    }

    @Override
    public void setRemoved() {
        if (!isRemoved()) {
            var level = getLevel();

            if (level != null && !level.isClientSide) {
                PowerSystem.get((ServerLevel) level).unregisterNode(worldPosition, powerNode);
            }
        }

        super.setRemoved();
    }

    /**
     * Built into or landed from a ship: the breakers turn with a rotated landing. The grid needs nothing (the block
     * entity links on its first tick). Subclasses that store other positions fix them too, and call this.
     */
    @Override
    public void onShipMove(com.human.common.gameplay.ship.ShipMove move) {
        if (move.rotated()) {
            ports.rotate(move);
            setChanged();
        }
    }

    /**
     * Placed by a rotated or mirrored structure: the breakers turn to the faces they now point at. Subclasses with
     * links to other blocks or world-tied data fix those too, and call this.
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        if (com.human.common.gameplay.worldgen.structure.StructurePlacement.turns(mirror, rotation)) {
            ports.turn(mirror, rotation);
            setChanged();
        }
    }

    public void setHasInitialized(boolean hasInitialized) {
        this.hasInitialized = hasInitialized;
    }

    public boolean hasInitialized() {
        return hasInitialized;
    }
}
