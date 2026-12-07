package com.human.common.gameplay.aquarium;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Nov 2 - one block of a lab aquarium tank. Only the MASTER (the tank's lowest north-west block) holds the fish and
 * decorations; every block knows its master and the tank's size.
 * <p>
 * [stated] Nov 2 capacities: fish about 1 1/3 per block, at least 2 and at most 24 (12 in a 3x3x1); decorations 6 per
 * floor block. Data rule (as the cryo chambers): every change is saved (setChanged) and sent to clients, nothing is
 * ever deleted on unload, and a re-form puts everything back or drops it - see {@link AquariumFormation}.
 * </p>
 */
public class AquariumTankBlockEntity extends BlockEntity implements com.blib.api.common.block.v1.StructurePlacedBlockEntity, com.human.common.gameplay.worldgen.structure.StructureReforms.Reformable, com.human.common.gameplay.ship.ShipMoveAware {

    public static final int MAX_FISH = 24;

    private BlockPos master;

    private int sx = 1, sy = 1, sz = 1;

    private final List<ItemStack> fish = new ArrayList<>();

    private final List<ItemStack> decor = new ArrayList<>();

    /**
     * Dec 7 - whether {@link #master} came from the saved offset (true) or from an older save's world position (false).
     * A world position is only right in the world and spot it was saved in - not in a structure, not after a ship move
     * - so the master is now saved as an offset too and read back from it.
     */
    private boolean masterFromOffset = true;

    /** Dec 7 - waiting to be re-formed after a turned structure placed it. Saved, so a restart cannot lose it. */
    private boolean structureReform;

    public AquariumTankBlockEntity(BlockPos pos, BlockState state) {
        super(com.human.common.registry.init.HumanAquarium.AQUARIUM_TANK_BLOCK_ENTITY.get(), pos, state);
        this.master = pos;
    }

    // ---- shape

    public boolean isMaster() {
        return master.equals(worldPosition);
    }

    public BlockPos masterPos() {
        return master;
    }

    /** The master block entity of this block's tank, or null if it is not loaded. */
    public @Nullable AquariumTankBlockEntity master() {
        if (isMaster()) {
            return this;
        }

        return level != null && level.isLoaded(master) && level.getBlockEntity(master) instanceof AquariumTankBlockEntity tank
            ? tank
            : null;
    }

    public int sizeX() {
        return sx;
    }

    public int sizeY() {
        return sy;
    }

    public int sizeZ() {
        return sz;
    }

    /** @return whether anything changed */
    public boolean setShape(BlockPos master, int sx, int sy, int sz) {
        if (structureReform) {
            structureReform = false;
            setChanged();
        }

        masterFromOffset = true;
        var changed = !master.equals(this.master) || this.sx != sx || this.sy != sy || this.sz != sz;
        this.master = master.immutable();
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;

        if (changed) {
            setChanged();
        }

        return changed;
    }

    public static int fishCapacity(int blocks) {
        return Math.max(2, Math.min(MAX_FISH, (int) Math.ceil(blocks * 4.0 / 3.0)));
    }

    public static int decorCapacity(int floorBlocks) {
        return 6 * floorBlocks;
    }

    public int fishCapacity() {
        return fishCapacity(sx * sy * sz);
    }

    public int decorCapacity() {
        return decorCapacity(sx * sz);
    }

    // ---- contents (master only)

    public int fishCount() {
        return fish.size();
    }

    public int decorCount() {
        return decor.size();
    }

    public List<ItemStack> fish() {
        return java.util.Collections.unmodifiableList(fish);
    }

    public List<ItemStack> decor() {
        return java.util.Collections.unmodifiableList(decor);
    }

    public void addFish(ItemStack bucket) {
        fish.add(bucket);
        markUpdated();
    }

    public ItemStack removeLastFish() {
        var out = fish.isEmpty() ? ItemStack.EMPTY : fish.remove(fish.size() - 1);
        markUpdated();
        return out;
    }

    public void addDecor(ItemStack item) {
        decor.add(item);
        markUpdated();
    }

    /** True when this tank is long enough for the item's creature ([stated] Nov 2: 1.5 x its in-tank length). */
    public boolean fits(ItemStack item) {
        return AquariumCreatures.fits(item, Math.max(sizeX(), sizeZ()));
    }

    /** Takes out the fish at {@code index} (the list closes up), or EMPTY. */
    public ItemStack removeFishAt(int index) {
        if (index < 0 || index >= fish.size()) {
            return ItemStack.EMPTY;
        }
        var out = fish.remove(index);
        markUpdated();
        return out;
    }

    /** Takes out the decoration at {@code index} (the list closes up), or EMPTY. */
    public ItemStack removeDecorAt(int index) {
        if (index < 0 || index >= decor.size()) {
            return ItemStack.EMPTY;
        }
        var out = decor.remove(index);
        markUpdated();
        return out;
    }

    /** Everything this tank holds, removed - for a re-form or a break. Fish first, then decorations. */
    public List<ItemStack> takeAll() {
        var out = new ArrayList<ItemStack>(fish);
        out.addAll(decor);
        fish.clear();
        decor.clear();
        setChanged();
        return out;
    }

    /**
     * Puts held items back after a re-form, as far as capacity allows.
     *
     * @return what did not fit (to be dropped, never deleted)
     */
    public List<ItemStack> putBack(List<ItemStack> items) {
        var rest = new ArrayList<ItemStack>();

        for (var item : items) {
            if (item.isEmpty()) {
                continue;
            }

            // a creature too big for what the tank is now (it shrank on a re-form) is handed back, never lost
            if (AquariumCreatures.isFishBucket(item) && fish.size() < fishCapacity() && fits(item)) {
                fish.add(item);
            } else if (!AquariumCreatures.isFishBucket(item) && decor.size() < decorCapacity()) {
                decor.add(item);
            } else {
                rest.add(item);
            }
        }

        markUpdated();
        return rest;
    }

    // ---- saving and sync

    public void markUpdated() {
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("Master", master.asLong());
        var offset = master.subtract(worldPosition);
        tag.putIntArray("MasterOffset", new int[] { offset.getX(), offset.getY(), offset.getZ() });

        if (structureReform) {
            tag.putBoolean("StructureReform", true);
        }

        tag.putInt("SizeX", sx);
        tag.putInt("SizeY", sy);
        tag.putInt("SizeZ", sz);
        tag.put("Fish", save(fish, registries));
        tag.put("Decor", save(decor, registries));
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        var offset = tag.getIntArray("MasterOffset");

        if (offset.length == 3) {
            master = worldPosition.offset(offset[0], offset[1], offset[2]);
            masterFromOffset = true;
        } else {
            master = tag.contains("Master") ? BlockPos.of(tag.getLong("Master")) : worldPosition;
            masterFromOffset = !tag.contains("Master");
        }

        structureReform = tag.getBoolean("StructureReform");

        // Data replaced in a live world (WorldEdit pasting, a command): check the tank once its chunks load.
        if (level != null) {
            com.human.common.gameplay.worldgen.structure.StructureReforms.joined(this, level, worldPosition);
        }
        sx = Math.max(1, tag.getInt("SizeX"));
        sy = Math.max(1, tag.getInt("SizeY"));
        sz = Math.max(1, tag.getInt("SizeZ"));
        load(tag.getList("Fish", Tag.TAG_COMPOUND), fish, registries);
        load(tag.getList("Decor", Tag.TAG_COMPOUND), decor, registries);
    }

    // ---- structures and ships (Dec 7)

    /**
     * Placed by a structure. [stated] "fix that tank rotation issue because cryotanks and such can be larger fluid
     * tanks aquariums basically any multiblock". Turned or mirrored, the master is on a corner the layout does not
     * expect and every block is stamped for the old direction, so the tank is re-formed once all of it is loaded (see
     * {@link StructureReforms}); the fish and decorations move to the new master. A tank saved before masters were kept
     * as offsets has no usable master here at all, so each block becomes its own master (keeping what it holds) and the
     * re-form joins them up again.
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        if (!masterFromOffset) {
            master = worldPosition;
            masterFromOffset = true;
        } else if (com.human.common.gameplay.worldgen.structure.StructurePlacement.turns(mirror, rotation)) {
            master = worldPosition.offset(
                com.human.common.gameplay.worldgen.structure.StructurePlacement.turnOffset(master.subtract(worldPosition), mirror, rotation)
            );
        } else {
            return;
        }

        structureReform = true;
        setChanged();

        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            com.human.common.gameplay.worldgen.structure.StructureReforms.queue(serverLevel, worldPosition);
        }
    }

    @Override
    public void setLevel(net.minecraft.world.level.@NotNull Level level) {
        super.setLevel(level);
        com.human.common.gameplay.worldgen.structure.StructureReforms.joined(this, level, worldPosition);
    }

    /**
     * A master of more than one block checks itself when it loads, in case something turned it; a block whose master
     * came from an older save's world position checks too, in case something moved it.
     */
    @Override
    public boolean checkOnJoin() {
        return isMaster() ? sx * sy * sz > 1 : !masterFromOffset;
    }

    @Override
    public boolean formedCorrectly(net.minecraft.server.level.ServerLevel level) {
        if (isMaster()) {
            for (var dx = 0; dx < sx; dx++) {
                for (var dy = 0; dy < sy; dy++) {
                    for (var dz = 0; dz < sz; dz++) {
                        if (
                            !(level.getBlockEntity(worldPosition.offset(dx, dy, dz)) instanceof AquariumTankBlockEntity tank)
                                || !tank.master.equals(worldPosition)
                        ) {
                            return false;
                        }
                    }
                }
            }

            return true;
        }

        return hasValidMaster(level);
    }

    /** Whether this block's master is a loaded master whose box this block is in. */
    private boolean hasValidMaster(net.minecraft.server.level.ServerLevel level) {
        if (isMaster()) {
            return true;
        }

        if (!(level.getBlockEntity(master) instanceof AquariumTankBlockEntity tank) || !tank.isMaster()) {
            return false;
        }

        var dx = worldPosition.getX() - master.getX();
        var dy = worldPosition.getY() - master.getY();
        var dz = worldPosition.getZ() - master.getZ();
        return dx >= 0 && dy >= 0 && dz >= 0 && dx < tank.sx && dy < tank.sy && dz < tank.sz;
    }

    @Override
    public boolean structureReformPending() {
        return structureReform;
    }

    @Override
    public int structureReformReach() {
        return AquariumFormation.MAX_LONG;
    }

    @Override
    public void structureReform(net.minecraft.server.level.ServerLevel level) {
        structureReform = false;
        setChanged();

        // Every block whose master is gone or does not hold it becomes its own master first - keeping whatever it
        // holds - so the re-form finds every fish and decoration, including an old master's from an older save.
        var seen = new java.util.HashSet<BlockPos>();
        var queue = new java.util.ArrayDeque<BlockPos>();
        var limit = AquariumFormation.MAX_LONG * AquariumFormation.MAX_SHORT * AquariumFormation.MAX_HEIGHT;
        var stale = new ArrayList<AquariumTankBlockEntity>();
        queue.add(worldPosition);
        seen.add(worldPosition);

        while (!queue.isEmpty() && seen.size() <= limit) {
            var pos = queue.poll();

            if (!(level.getBlockEntity(pos) instanceof AquariumTankBlockEntity tank)) {
                continue;
            }

            if (!tank.hasValidMaster(level)) {
                stale.add(tank);
            }

            for (var direction : net.minecraft.core.Direction.values()) {
                var next = pos.relative(direction);

                if (seen.add(next) && level.getBlockState(next).getBlock() instanceof AquariumTankBlock) {
                    queue.add(next);
                }
            }
        }

        for (var tank : stale) {
            tank.master = tank.worldPosition;
            tank.masterFromOffset = true;
            tank.sx = 1;
            tank.sy = 1;
            tank.sz = 1;
            tank.setChanged();
        }

        AquariumFormation.reform(level, worldPosition);
    }

    /**
     * Moved with a ship. The master follows the tank: kept as an offset, turned with a turned landing. A master from an
     * older save's world position is worked out from where this block was before the move.
     */
    @Override
    public void onShipMove(com.human.common.gameplay.ship.ShipMove move) {
        BlockPos offset;

        if (masterFromOffset) {
            offset = master.subtract(worldPosition);
        } else {
            var before = move.original(worldPosition);
            offset = before == null ? BlockPos.ZERO : master.subtract(before);
            masterFromOffset = true;
        }

        master = worldPosition.offset(move.rotateOffset(offset));
        setChanged();
    }

    /** After the whole batch: a tank that landed turned is re-formed once, from its master, so its corner is right. */
    @Override
    public void afterShipMove(com.human.common.gameplay.ship.ShipMove move) {
        if (move.rotated() && isMaster()) {
            AquariumFormation.reform(move.level(), worldPosition);
        }
    }

    private static ListTag save(List<ItemStack> items, HolderLookup.Provider registries) {
        var list = new ListTag();

        for (var item : items) {
            if (!item.isEmpty()) {
                list.add(item.save(registries));
            }
        }

        return list;
    }

    private static void load(ListTag list, List<ItemStack> into, HolderLookup.Provider registries) {
        into.clear();

        for (int i = 0; i < list.size(); i++) {
            ItemStack.parse(registries, list.getCompound(i)).ifPresent(into::add);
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
