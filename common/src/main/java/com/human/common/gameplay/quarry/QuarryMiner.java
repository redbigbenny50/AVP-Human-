package com.human.common.gameplay.quarry;

import com.human.common.gameplay.fluid.FluidContent;
import com.human.common.registry.init.HumanQuarry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * The quarry's digging: a whole chunk layer by layer, top to bottom, then the next chunk.
 * <p>
 * Kept cheap: a fixed budget per tick (a layer's 256 positions spread over {@code secondsPerLayer}); blocks removed
 * with normal updates so attached blocks pop and gravel falls, while QuarryDigSeal keeps liquids out; air costs one
 * read; structures looked up once per chunk; clients updated once per layer; and it never loads a chunk.
 */
final class QuarryMiner {

    /** Positions in one chunk layer. */
    static final int LAYER = 16 * 16;

    /** Blocks per tick the cutter rises and (below) the head travels between chunks; the renderer uses the same. */
    static final double RISE_PER_TICK = 0.5D;

    static final double TRAVEL_PER_TICK = 0.25D;

    /**
     * Most positions LOOKED AT in one tick. Empty ones (air, liquid, nothing to dig) cost no time, so this is what
     * bounds the work instead: one layer's worth, so an all-air layer is passed in a single tick.
     */
    static final int MAX_SCAN_PER_TICK = LAYER;

    /** The most mining time that can be saved up while passing empty space - stops a burst on the first solid block. */
    private static final double MAX_CARRY = 4.0D;

    private final QuarryTerminalBlockEntity terminal;

    /** Which chunk of the area, the layer's Y, and the next position in that layer (0-255). */
    private int chunk;

    private int layerY = Integer.MIN_VALUE;

    private int cursor;

    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

    /** Fractional positions owed this tick - the budget's remainder, so the pace is exact at any speed. */
    private double carry;

    /** Ticks still to wait while the cutter rises and the head moves to the next chunk. */
    private int travelTicks;

    /** Blocks actually dug in this area (the PROGRESS tab's BLOCKS MINED). */
    private int mined;

    /** True once the whole area is done; START begins again from the top. */
    private boolean finished;

    /** The drops that last did not fit (not saved: worked out again from the block on load). Null = not stuck. */
    private @org.jetbrains.annotations.Nullable List<ItemStack> stuckDrops;

    /** The liquid that last did not fit in the tank. Null = not stuck. */
    private net.minecraft.world.level.material.@org.jetbrains.annotations.Nullable Fluid stuckFluid;

    /** Drops that did not fit; mining waits until they do. */
    private final List<ItemStack> overflow = new ArrayList<>();

    /** Highest Y of any structure piece in the current chunk, or MIN_VALUE for none. Looked up once per chunk. */
    /** Whether the chunk being dug is ocean or river - looked up once per chunk, like the structures. */
    private boolean waterChunk;

    private int waterChunkIndex = -1;

    QuarryMiner(QuarryTerminalBlockEntity terminal) {
        this.terminal = terminal;
    }

    // ------------------------------------------------------------------------------------------------------------
    // State
    // ------------------------------------------------------------------------------------------------------------

    boolean finished() {
        return finished;
    }

    int mined() {
        return mined;
    }

    int chunkIndex() {
        return chunk;
    }

    int layerY() {
        return layerY == Integer.MIN_VALUE ? terminal.startY() : layerY;
    }

    /** Layers still to dig in the whole area, counting the current one - what TIME LEFT and AREA DONE are built on. */
    int layersLeft(int chunks) {
        if (finished || chunks == 0) {
            return 0;
        }

        var perChunk = layersPerChunk();
        var here = Math.max(0, layerY() - terminal.bottomY() + 1);

        return Math.max(0, chunks - chunk - 1) * perChunk + Math.min(perChunk, here);
    }

    int layersPerChunk() {
        return Math.max(0, terminal.startY() - terminal.bottomY() + 1);
    }

    /** Starts the area over - a new area was confirmed, or the finished one was started again. */
    void reset() {
        chunk = 0;
        layerY = Integer.MIN_VALUE;
        cursor = 0;
        areaCleared = false;
        clearChunk = 0;
        clearColumn = 0;
        verifying = false;
        rechecks = 0;
        sectionSkips = 0;
        bedrockFloorY = Integer.MIN_VALUE;
        refusedBlocks = 0;
        refusedHere.clear();
        carry = 0.0D;
        travelTicks = 0;
        finished = false;
        structureBoxesChunk = null;
        waterChunkIndex = -1;
        stuckDrops = null;
        stuckFluid = null;
        mined = 0;
        releaseFields();
    }

    // ------------------------------------------------------------------------------------------------------------
    // The dig
    // ------------------------------------------------------------------------------------------------------------

    /** One powered tick of mining. Returns the status to show. */
    QuarryTerminalBlockEntity.Status tick(ServerLevel level, List<ChunkPos> chunks) {
        areaSize = chunks.size();

        if (finished) {
            return QuarryTerminalBlockEntity.Status.READY;
        }

        if (!flushOverflow()) {
            return QuarryTerminalBlockEntity.Status.STORAGE_FULL;
        }

        // Stay FULL until there is really room, or the status (and the terminal screen) flips every tick between MINING
        // and FULL. While stuck only the waiting drops are checked; no block is read or rolled.
        if (stuckDrops != null) {
            if (!fits(stuckDrops)) {
                return QuarryTerminalBlockEntity.Status.STORAGE_FULL;
            }

            stuckDrops = null;
        }

        // Same for a full tank (DRAIN LIQUIDS = COLLECT): stay TANK FULL until a bucket of that liquid fits.
        if (stuckFluid != null) {
            if (terminal.tank().insert(stuckFluid, FluidContent.BUCKET, true) < FluidContent.BUCKET) {
                return QuarryTerminalBlockEntity.Status.TANK_FULL;
            }

            stuckFluid = null;
        }

        if (travelTicks > 0) {
            travelTicks--;
            return QuarryTerminalBlockEntity.Status.MINING;
        }

        if (chunk >= chunks.size()) {
            finish();
            return QuarryTerminalBlockEntity.Status.READY;
        }

        // The whole area inside the frame is cleared by the lasers once, before the first cut.
        if (!areaCleared) {
            return clearArea(level, chunks);
        }

        var target = chunks.get(chunk);

        if (!level.hasChunk(target.x, target.z)) {
            return QuarryTerminalBlockEntity.Status.WAITING;
        }

        if (layerY == Integer.MIN_VALUE) {
            layerY = terminal.startY();
            cursor = 0;
            terminal.miningMoved();
        }

        // The bottom was reached: the chunk is checked before the drill may leave it.
        if (verifying) {
            return verify(level, target, chunks);
        }

        carry = Math.min(MAX_CARRY, carry + LAYER / (terminal.secondsPerLayer() * 20.0D));

        if (waterChunkIndex != chunk) {
            waterChunkIndex = chunk;
            waterChunk = isOceanOrRiver(level, target);
        }

        var drain = terminal.settings().get(QuarrySettings.Option.DRAIN_LIQUIDS);

        // Keep liquid out of this chunk while it is dug (QuarryDigSeal), except an ocean or river chunk with DRAIN off,
        // where the sea is meant to carry on down the hole.
        if (waterChunk && drain == DRAIN_OFF) {
            QuarryDigSeal.clear(this);
        } else {
            QuarryDigSeal.set(this, level, target, terminal.bottomY(), terminal.startY());
        }

        // Empty positions cost no time, so an empty layer passes in one tick, and an all-air chunk section (16 layers)
        // is skipped in one step from the section's own air flag.
        for (int scanned = 0; scanned < MAX_SCAN_PER_TICK; scanned++) {
            if (cursor == 0 && skipEmptySection(level, target)) {
                sectionSkips++;

                if (layerY < floorY()) {
                    startVerify();
                    break;
                }

                continue;
            }

            // One reused position for the scan (up to 256 reads a tick through empty space); a fresh one only for a
            // spot that is actually worked.
            probe.set(target.getMinBlockX() + (cursor & 15), layerY, target.getMinBlockZ() + (cursor >> 4));

            var state = level.getBlockState(probe);

            // A layer with bedrock is the last one the drill digs - see bedrockFloorY.
            if (state.is(net.minecraft.world.level.block.Blocks.BEDROCK) && layerY > bedrockFloorY) {
                bedrockFloorY = layerY;
                terminal.setChanged();
            }

            // PRESERVE STRUCTURES: anything inside a structure's box is left alone and the drill carries on past it.
            // Skipped like air: no time spent, nothing removed.
            if (!isEmpty(state, drain) && !preserved(level, probe, target, state)) {
                if (carry < 1.0D) {
                    break;
                }

                var at = probe.immutable();

                var result = state.getBlock() instanceof LiquidBlock ? drainLiquid(level, at, state, drain) : mine(level, at, state);

                if (result != Result.DONE) {
                    // Drops or liquid did not fit: the block is kept for the next try, and the clock stops with it.
                    carry = 0.0D;
                    return result == Result.TANK_FULL
                        ? QuarryTerminalBlockEntity.Status.TANK_FULL
                        : QuarryTerminalBlockEntity.Status.STORAGE_FULL;
                }

                carry -= 1.0D;

                if (!(state.getBlock() instanceof LiquidBlock)) {
                    mined++;
                }
            }

            if (++cursor >= LAYER) {
                cursor = 0;
                layerY--;

                if (layerY < floorY()) {
                    startVerify();
                    break;
                }

                terminal.miningMoved();
            }
        }

        return QuarryTerminalBlockEntity.Status.MINING;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Clearing the frame: the lasers clear everything inside the frame before the first cut
    // ------------------------------------------------------------------------------------------------------------

    /*
     * Before the first cut of a job, the lasers sweep every column of the area: inside the frame (terminal level to 2
     * above the frame) everything is atomized; above that only plants and trees, so tall trees go but hills stay. Never
     * touched: block entities, unbreakable blocks, the quarry, liquids, and anything a claim mod refuses the owner.
     * Nothing drops. Bounded to CLEAR_COLUMNS_PER_TICK columns and ZAPS_PER_TICK blocks a tick.
     */

    /** The frame's inside: the 4-block gap, the frame's own level and the 2 air blocks above it. */
    private static final int FRAME_HEIGHT = 7;

    /** Columns looked at per tick, and blocks atomized per tick at most. */
    private static final int CLEAR_COLUMNS_PER_TICK = 4;

    private static final int ZAPS_PER_TICK = 12;

    private boolean areaCleared;

    private int clearChunk;

    private int clearColumn;

    /** One tick of the sweep. Returns the status to show; flips {@link #areaCleared} when the whole area is done. */
    private QuarryTerminalBlockEntity.Status clearArea(ServerLevel level, List<ChunkPos> chunks) {
        var zapped = 0;
        var lasered = false;
        var at = new BlockPos.MutableBlockPos();
        var floor = terminal.startY();
        var frameTop = floor + FRAME_HEIGHT;

        for (int columns = 0; columns < CLEAR_COLUMNS_PER_TICK && clearChunk < chunks.size(); columns++) {
            var target = chunks.get(clearChunk);

            // Never load a chunk to clear it.
            if (!level.hasChunk(target.x, target.z)) {
                return QuarryTerminalBlockEntity.Status.WAITING;
            }

            var x = target.getMinBlockX() + (clearColumn & 15);
            var z = target.getMinBlockZ() + (clearColumn >> 4);
            var top = Math.max(frameTop, level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z));
            var columnDone = true;

            for (int y = top; y > floor; y--) {
                at.set(x, y, z);

                var state = level.getBlockState(at);
                var inFrame = y <= frameTop;

                if (state.isAir() || !state.getFluidState().isEmpty()) {
                    continue;
                }

                if (!inFrame && !isVegetation(state) || QuarryTerminalBlockEntity.isProtected(level, at, state)) {
                    continue;
                }

                // PRESERVE STRUCTURES: a structure standing inside the frame (a village house, a ruin) is left too.
                if (preserved(level, at, target, state)) {
                    continue;
                }

                if (!QuarryProtection.check(level, at, terminal.ownerId())) {
                    continue;
                }

                if (zapped >= ZAPS_PER_TICK) {
                    columnDone = false;
                    break;
                }

                popAttached(level, at);
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                collapsePortalsAround(level, at, state);
                zapped++;

                if (!lasered) {
                    terminal.fireLaser(level, at.immutable());
                    lasered = true;
                }
            }

            if (!columnDone) {
                return QuarryTerminalBlockEntity.Status.MINING;
            }

            if (++clearColumn >= LAYER) {
                clearColumn = 0;
                clearChunk++;
            }
        }

        if (clearChunk >= chunks.size()) {
            areaCleared = true;
        }

        return QuarryTerminalBlockEntity.Status.MINING;
    }

    /** Plants and trees - what the lasers clear ABOVE the frame. Never liquids, never solid terrain. */
    private static boolean isVegetation(BlockState state) {
        if (state.isAir() || !state.getFluidState().isEmpty()) {
            return false;
        }

        var block = state.getBlock();

        return state.canBeReplaced()
            || state.is(net.minecraft.tags.BlockTags.LEAVES)
            || state.is(net.minecraft.tags.BlockTags.LOGS)
            || state.is(net.minecraft.tags.BlockTags.FLOWERS)
            || state.is(net.minecraft.tags.BlockTags.SAPLINGS)
            || state.is(net.minecraft.tags.BlockTags.CROPS)
            || block instanceof net.minecraft.world.level.block.BushBlock
            || block instanceof net.minecraft.world.level.block.VineBlock
            || block instanceof net.minecraft.world.level.block.CactusBlock
            || block instanceof net.minecraft.world.level.block.SugarCaneBlock
            || block instanceof net.minecraft.world.level.block.BambooStalkBlock
            || block instanceof net.minecraft.world.level.block.HugeMushroomBlock
            || block instanceof net.minecraft.world.level.block.CocoaBlock;
    }

    /** Nothing to do here: air, or a liquid while DRAIN LIQUIDS is OFF (it is left standing, held by the field). */
    private static boolean isEmpty(BlockState state, int drain) {
        return state.isAir() || drain == DRAIN_OFF && state.getBlock() instanceof LiquidBlock;
    }

    /** DRAIN LIQUIDS: 0 OFF (leave liquids, hold them back), 1 COLLECT (into the tank), 2 VOID. */
    static final int DRAIN_OFF = 0;

    static final int DRAIN_COLLECT = 1;

    enum Result {
        DONE,
        STORAGE_FULL,
        TANK_FULL
    }

    /**
     * DRAIN LIQUIDS on: a source block goes into the tank as a bucket (COLLECT) or is deleted (VOID); flowing liquid is
     * just cleared. With COLLECT and no room in the tank it waits, like a full storage.
     */
    private Result drainLiquid(ServerLevel level, BlockPos at, BlockState state, int drain) {
        var fluid = state.getFluidState();

        if (drain == DRAIN_COLLECT && fluid.isSource()) {
            var tank = terminal.tank();
            var source = fluid.getType();

            if (tank.insert(source, FluidContent.BUCKET, true) < FluidContent.BUCKET) {
                stuckFluid = source;
                return Result.TANK_FULL;
            }

            tank.insert(source, FluidContent.BUCKET, false);
        }

        clear(level, at);

        return Result.DONE;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Containment field
    // ------------------------------------------------------------------------------------------------------------

    /** Sides liquid could pour in from: the four around, and above (liquid never flows up). */
    private static final net.minecraft.core.Direction[] POUR_SIDES = {
        net.minecraft.core.Direction.NORTH,
        net.minecraft.core.Direction.SOUTH,
        net.minecraft.core.Direction.EAST,
        net.minecraft.core.Direction.WEST,
        net.minecraft.core.Direction.UP
    };

    /** Field blocks raised in the chunk being dug - taken down when the drill moves on. */
    private long[] fields = new long[0];

    private int fieldCount;

    /** Field blocks of chunks already finished, still being taken down a few a tick. */
    private long[] clearing = new long[0];

    private int clearingCount;

    /** Field blocks taken down per tick: bounded, because each lets liquid pour in and flow. */
    private static final int CLEAR_PER_TICK = 16;

    /**
     * Empties a dug spot. If liquid touches it, a containment field block takes its place instead of air, so nearby
     * water cannot pour in while the drill works; the field clears when the drill moves on. Five fluid reads per dug
     * block.
     */
    private void clear(ServerLevel level, BlockPos at) {
        // Read before it is replaced: a portal frame block must tell its portal it is gone.
        var removed = level.getBlockState(at);

        // Broken like a player: whatever is mounted on this block pops now (drops into storage).
        popAttached(level, at);

        // Ocean or river chunk with DRAIN off: a dug spot that water touches simply becomes still water, so the sea
        // carries on down the hole as if the drill were passing through air. No field, nothing to take down later.
        if (waterChunk && terminal.settings().get(QuarrySettings.Option.DRAIN_LIQUIDS) == DRAIN_OFF) {
            for (var side : POUR_SIDES) {
                if (level.getFluidState(at.relative(side)).is(net.minecraft.tags.FluidTags.WATER)) {
                    level.setBlock(at, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
                    collapsePortalsAround(level, at, removed);
                    return;
                }
            }
        }

        for (var side : POUR_SIDES) {
            if (!level.getFluidState(at.relative(side)).isEmpty()) {
                // Broken like a player first (attached blocks pop), then the field goes in the same tick: liquid only
                // moves on its own later tick, so it never gets through.
                level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                level.setBlock(
                    at,
                    HumanQuarry.QUARRY_CONTAINMENT_FIELD.get().defaultBlockState(),
                    Block.UPDATE_ALL
                );

                if (fieldCount == fields.length) {
                    fields = java.util.Arrays.copyOf(fields, Math.max(64, fields.length * 2));
                }

                fields[fieldCount++] = at.asLong();
                collapsePortalsAround(level, at, removed);
                return;
            }
        }

        level.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        collapsePortalsAround(level, at, removed);
    }

    /**
     * Pops the block-attached entities on {@code at} (item frames, paintings, leash knots, other mods') now, the way
     * vanilla does, instead of waiting for vanilla's 5 s check, which a solid field block would also fool. Drops go
     * into the quarry's storage. Fixed frames stay; a leash knot's animals let go and the leads go to storage.
     */
    private void popAttached(ServerLevel level, BlockPos at) {
        var block = new net.minecraft.world.phys.AABB(at);
        var around = block.inflate(1.0D);

        for (var entity : level.getEntitiesOfClass(net.minecraft.world.entity.decoration.BlockAttachedEntity.class, around)) {
            if (entity.isRemoved() || !mountedOn(entity, at, block)) {
                continue;
            }

            if (entity instanceof net.minecraft.world.entity.decoration.ItemFrame frame && isFixed(frame)) {
                continue;
            }

            if (entity instanceof net.minecraft.world.entity.decoration.LeashFenceKnotEntity knot) {
                releaseLeashes(level, knot);
            }

            var catchment = entity.getBoundingBox().inflate(2.0D);
            var before = new java.util.HashSet<>(
                level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, catchment)
            );
            entity.discard();
            entity.dropItem(null);

            for (var item : level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, catchment)) {
                if (!item.isRemoved() && !before.contains(item)) {
                    store(item.getItem().copy());
                    item.discard();
                }
            }
        }
    }

    /** A hanging entity is mounted on the block just behind it (a painting on any of the blocks behind it). */
    private static boolean mountedOn(
        net.minecraft.world.entity.decoration.BlockAttachedEntity entity,
        BlockPos at,
        net.minecraft.world.phys.AABB block
    ) {
        if (entity instanceof net.minecraft.world.entity.decoration.HangingEntity hanging) {
            var back = hanging.getDirection().getOpposite();

            return hanging.getBoundingBox()
                .move(back.getStepX() * 0.5D, back.getStepY() * 0.5D, back.getStepZ() * 0.5D)
                .intersects(block);
        }

        return entity.getPos().equals(at);
    }

    /** Vanilla never pops a frame set as fixed (map art); it keeps the flag only in its saved data. */
    private static boolean isFixed(net.minecraft.world.entity.decoration.ItemFrame frame) {
        return frame.saveWithoutId(new net.minecraft.nbt.CompoundTag()).getBoolean("Fixed");
    }

    /** The animals tied to a popped leash knot let go; each lead goes to storage, as the knot's drop. */
    private void releaseLeashes(ServerLevel level, net.minecraft.world.entity.decoration.LeashFenceKnotEntity knot) {
        for (
            var tied : level.getEntities(
                knot,
                knot.getBoundingBox().inflate(12.0D),
                candidate -> candidate instanceof net.minecraft.world.entity.Leashable leashable
                    && leashable.getLeashHolder() == knot
            )
        ) {
            ((net.minecraft.world.entity.Leashable) tied).dropLeash(true, false);
            store(new ItemStack(net.minecraft.world.item.Items.LEAD));
        }
    }

    /**
     * Tells portal blocks next to a removed obsidian block that their frame changed, so the portal collapses as when a
     * player breaks it. Normal block updates already do this; this is a cheap second nudge (obsidian only).
     */
    static void collapsePortalsAround(ServerLevel level, BlockPos removed, BlockState removedState) {
        if (!removedState.is(Blocks.OBSIDIAN)) {
            return;
        }

        for (var direction : net.minecraft.core.Direction.values()) {
            var neighbour = removed.relative(direction);

            if (level.getBlockState(neighbour).is(Blocks.NETHER_PORTAL)) {
                level.neighborShapeChanged(
                    direction.getOpposite(),
                    Blocks.AIR.defaultBlockState(),
                    neighbour,
                    removed.immutable(),
                    Block.UPDATE_ALL,
                    512
                );
            }
        }
    }

    /**
     * A field block sealed by QuarryDigSeal when liquid tried to spread into the chunk being dug: it joins this chunk's
     * fields, so it comes down with them.
     */
    void registerField(BlockPos pos) {
        if (fieldCount == fields.length) {
            fields = java.util.Arrays.copyOf(fields, Math.max(64, fields.length * 2));
        }

        fields[fieldCount++] = pos.asLong();
    }

    /** The chunk is done: its field blocks join the queue to come down, a few a tick. */
    void releaseFields() {
        // The drill is leaving this chunk (moving on, finished, retracted, broken): it no longer holds liquid out.
        QuarryDigSeal.clear(this);

        if (fieldCount == 0) {
            return;
        }

        if (clearingCount + fieldCount > clearing.length) {
            clearing = java.util.Arrays.copyOf(clearing, clearingCount + fieldCount);
        }

        System.arraycopy(fields, 0, clearing, clearingCount, fieldCount);
        clearingCount += fieldCount;
        fieldCount = 0;
        fields = new long[0];
    }

    /**
     * Takes down queued field blocks, {@link #CLEAR_PER_TICK} at a time, with a full block update so liquid flows in
     * naturally. Runs every tick the terminal ticks, whether or not it is mining. Only removes blocks that are still
     * the field - anything a player put there since is left alone. Skips unloaded spots for later.
     */
    void tickClearing(ServerLevel level) {
        if (clearingCount == 0) {
            return;
        }

        var field = HumanQuarry.QUARRY_CONTAINMENT_FIELD.get();

        for (int done = 0; done < CLEAR_PER_TICK && clearingCount > 0; done++) {
            var pos = BlockPos.of(clearing[--clearingCount]);

            if (!level.isLoaded(pos)) {
                // Put it back at the front and stop: it waits for its chunk, nothing is lost.
                clearingCount++;
                break;
            }

            if (level.getBlockState(pos).is(field)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }
        }

        terminal.contentsChanged();
    }

    /**
     * Every field block this quarry raised, down now - the terminal was broken, so nothing would otherwise ever take
     * them down. One-off, so it is done in one go.
     */
    void dropAllFields(ServerLevel level) {
        releaseFields();

        while (clearingCount > 0) {
            var before = clearingCount;

            tickClearing(level);

            if (clearingCount == before) {
                // The rest are in unloaded chunks; they are plain blocks that break by hand.
                break;
            }
        }
    }

    /**
     * At the start of a layer: if its whole 16-high chunk section is air, drop straight below that section - one flag
     * read instead of thousands. True if it skipped.
     */
    private boolean skipEmptySection(ServerLevel level, ChunkPos target) {
        var chunk = level.getChunk(target.x, target.z);
        var index = chunk.getSectionIndex(layerY);

        if (index < 0 || index >= chunk.getSectionsCount() || !chunk.getSection(index).hasOnlyAir()) {
            return false;
        }

        var sectionBottom = net.minecraft.core.SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));

        layerY = sectionBottom - 1;
        terminal.miningMoved();

        return true;
    }

    /**
     * Mines one position. Returns false only when its drops would not fit, leaving the block untouched. Skipped
     * (returns true): air, liquids (handled by DRAIN LIQUIDS), unbreakable blocks, the quarry's own blocks, and
     * anything a claim or protection mod refuses the owner.
     */
    private Result mine(ServerLevel level, BlockPos at, BlockState state) {
        if (state.isAir() || state.getDestroySpeed(level, at) < 0.0F) {
            return Result.DONE;
        }

        if (
            state.getBlock() instanceof QuarryFrameBlock || state.getBlock() instanceof QuarryTerminalBlock
                || state.getBlock() instanceof QuarryContainmentBlock
        ) {
            return Result.DONE;
        }

        if (!mayBreak(level, at)) {
            // Counted, so the chunk's log line shows if a claim or protection mod refused blocks.
            refusedBlocks++;
            return Result.DONE;
        }

        var drops = drops(level, at, state);

        if (!fits(drops)) {
            stuckDrops = drops;
            return Result.STORAGE_FULL;
        }

        var blockEntity = level.getBlockEntity(at);

        // Containers give up what is in them to the quarry first, so nothing spills into the pit when the block goes.
        if (blockEntity instanceof Container container) {
            for (int slot = 0; slot < container.getContainerSize(); slot++) {
                var stack = container.removeItemNoUpdate(slot);

                if (!stack.isEmpty()) {
                    store(stack);
                }
            }

            // Some containers drop with their contents inside (a shulker box), so drops rolled while full would
            // duplicate the emptied contents. Rolled again now it is empty.
            drops = drops(level, at, state);
        }

        clear(level, at);

        for (var drop : drops) {
            store(drop);
        }

        return Result.DONE;
    }

    /** What a block gives: its loot with a diamond pickaxe, or - with PRESERVE SPAWNERS on - the spawner itself. */
    private List<ItemStack> drops(ServerLevel level, BlockPos at, BlockState state) {
        var blockEntity = level.getBlockEntity(at);

        // Spawners are collected keeping their type.
        if (state.is(Blocks.SPAWNER) && terminal.settings().get(QuarrySettings.Option.PRESERVE_SPAWNERS) == 0 && blockEntity != null) {
            var spawner = new ItemStack(Items.SPAWNER);

            BlockItem.setBlockEntityData(spawner, BlockEntityType.MOB_SPAWNER, blockEntity.saveWithoutMetadata(level.registryAccess()));

            // Marked as the quarry's, so it can be placed back with its mob in survival
            // (MixinBlockItem_QuarriedSpawner); vanilla only allows that for operators. Other spawners with data still
            // need an operator.
            var marker = new CompoundTag();

            marker.putBoolean("avp_human_quarried", true);
            spawner.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(marker));

            return List.of(spawner);
        }

        // A diamond pickaxe carrying whatever FORTUNE / SILK TOUCH books are in the terminal - built once, cached.
        return Block.getDrops(state, level, at, blockEntity, null, terminal.miningTool());
    }

    /** Whether all of {@code drops} would go into storage right now. Cheap: drops are one or two stacks. */
    private boolean fits(List<ItemStack> drops) {
        if (drops.isEmpty()) {
            return true;
        }

        var storage = terminal.storage();
        var free = 0;

        for (int slot = 0; slot < storage.getContainerSize() && free < drops.size(); slot++) {
            var held = storage.getItem(slot);

            if (held.isEmpty()) {
                free++;
            } else {
                for (var drop : drops) {
                    if (ItemStack.isSameItemSameComponents(held, drop) && held.getCount() + drop.getCount() <= held.getMaxStackSize()) {
                        free++;
                        break;
                    }
                }
            }
        }

        return free >= drops.size();
    }

    /**
     * Into storage, or held over if it does not quite fit (container contents can be larger than a check allows for).
     */
    private void store(ItemStack stack) {
        var left = terminal.storage().addItem(stack);

        if (!left.isEmpty()) {
            overflow.add(left);
        }

        terminal.contentsChanged();
    }

    /** Hands over and forgets the drops still waiting for storage room (the terminal is being broken). */
    List<ItemStack> takeOverflow() {
        var taken = new ArrayList<>(overflow);
        overflow.clear();
        return taken;
    }

    /** Pushes held-over drops into storage; true when nothing is left waiting. */
    private boolean flushOverflow() {
        if (overflow.isEmpty()) {
            return true;
        }

        for (var iterator = overflow.listIterator(); iterator.hasNext();) {
            var left = terminal.storage().addItem(iterator.next());

            if (left.isEmpty()) {
                iterator.remove();
            } else {
                iterator.set(left);
            }
        }

        terminal.contentsChanged();

        return overflow.isEmpty();
    }

    // ------------------------------------------------------------------------------------------------------------
    // The completion check
    // ------------------------------------------------------------------------------------------------------------

    /*
     * Reaching the bottom does not move the drill on by itself. The chunk is re-read top to bottom; if anything it
     * should have dug is still there (skipped, fallen in, placed), it goes back up to the highest such layer. Drainable
     * liquids count only as sources, so inflow cannot loop it, and it goes back at most MAX_RECHECKS times per chunk.
     * Read-only, VERIFY_READS_PER_TICK positions a tick.
     */

    private static final int VERIFY_READS_PER_TICK = 8192;

    private static final int MAX_RECHECKS = 3;

    private boolean verifying;

    private int verifyY;

    private int verifyCursor;

    private int rechecks;

    /** The area's chunk count, kept from the last tick - for the log line. */
    private int areaSize;

    /** How many blocks a claim or protection mod refused in this chunk - for the log line. */
    private int refusedBlocks;

    /**
     * Blocks a claim or protection mod refused in this chunk, so the checks after (the left-over pass, the next layer's
     * look) don't ask again: each ask fires a break event that every claim mod handles. Cleared when the drill moves to
     * another chunk or the area starts over, so a claim changed since is asked about afresh. Not saved.
     */
    private final it.unimi.dsi.fastutil.longs.LongOpenHashSet refusedHere = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();

    /** The protection check, remembering refusals for this chunk. */
    private boolean mayBreak(ServerLevel level, BlockPos at) {
        var key = at.asLong();

        if (refusedHere.contains(key)) {
            return false;
        }

        if (QuarryProtection.check(level, at, terminal.ownerId())) {
            return true;
        }

        refusedHere.add(key);
        return false;
    }

    /** How many all-air sections were skipped in this chunk - for the log line. */
    private int sectionSkips;

    /**
     * The highest layer of this chunk where the drill met bedrock, or MIN_VALUE. Nothing below it is dug or rechecked
     * (some world generators put blocks under bedrock). Per chunk, saved, cleared when the drill moves on.
     */
    private int bedrockFloorY = Integer.MIN_VALUE;

    /** The lowest layer the drill may work in this chunk: the set bottom, or the bedrock layer if that is higher. */
    private int floorY() {
        return Math.max(terminal.bottomY(), bedrockFloorY);
    }

    private void startVerify() {
        verifying = true;
        verifyY = terminal.startY();
        verifyCursor = 0;
    }

    private QuarryTerminalBlockEntity.Status verify(ServerLevel level, ChunkPos target, List<ChunkPos> chunks) {
        var drain = terminal.settings().get(QuarrySettings.Option.DRAIN_LIQUIDS);
        var at = new BlockPos.MutableBlockPos();

        for (int reads = 0; reads < VERIFY_READS_PER_TICK; reads++) {
            if (verifyY < floorY()) {
                verifying = false;
                logMove(
                    target,
                    bedrockFloorY > terminal.bottomY()
                        ? "finished: stopped at the bedrock layer (y " + bedrockFloorY + ") and the check found nothing left above it"
                        : "finished: reached the bottom and the check found nothing left"
                );
                nextChunk(chunks);
                return QuarryTerminalBlockEntity.Status.MINING;
            }

            at.set(target.getMinBlockX() + (verifyCursor & 15), verifyY, target.getMinBlockZ() + (verifyCursor >> 4));

            if (isLeftOver(level, at, level.getBlockState(at), drain)) {
                verifying = false;

                if (rechecks >= MAX_RECHECKS) {
                    logMove(target, "moved on after " + MAX_RECHECKS + " re-checks still found blocks (last at y " + verifyY + ")");
                    nextChunk(chunks);
                    return QuarryTerminalBlockEntity.Status.MINING;
                }

                rechecks++;
                com.human.Human.LOGGER.info(
                    "[Quarry {}] chunk {},{}: check found blocks left at y {} ({}), going back to dig them (re-check {} of {})",
                    terminal.getBlockPos().toShortString(),
                    target.x,
                    target.z,
                    verifyY,
                    level.getBlockState(at).getBlock().getDescriptionId(),
                    rechecks,
                    MAX_RECHECKS
                );
                layerY = verifyY;
                cursor = 0;
                terminal.miningMoved();
                return QuarryTerminalBlockEntity.Status.MINING;
            }

            if (++verifyCursor >= LAYER) {
                verifyCursor = 0;
                verifyY--;
            }
        }

        return QuarryTerminalBlockEntity.Status.MINING;
    }

    /** Whether the drill should still dig this - the same rules as mine() and drainLiquid(). */
    private boolean isLeftOver(ServerLevel level, BlockPos at, BlockState state, int drain) {
        if (isEmpty(state, drain) || preserved(level, at, new ChunkPos(at), state)) {
            return false;
        }

        if (state.getBlock() instanceof LiquidBlock) {
            return state.getFluidState().isSource();
        }

        if (state.getDestroySpeed(level, at) < 0.0F) {
            return false;
        }

        if (
            state.getBlock() instanceof QuarryFrameBlock || state.getBlock() instanceof QuarryTerminalBlock
                || state.getBlock() instanceof QuarryContainmentBlock
        ) {
            return false;
        }

        return mayBreak(level, at);
    }

    /** One log line every time the drill leaves a chunk, saying why. */
    private void logMove(ChunkPos target, String reason) {
        com.human.Human.LOGGER.info(
            "[Quarry {}] chunk {},{} ({} of {}): {} - dig at y {}, {} empty section(s) skipped, {} re-check(s), {} block(s) refused by protection",
            terminal.getBlockPos().toShortString(),
            target.x,
            target.z,
            chunk + 1,
            areaSize,
            reason,
            layerY,
            sectionSkips,
            rechecks,
            refusedBlocks
        );
    }

    /** The cutter rises, the head travels to the next chunk's centre, and digging starts again from the top there. */
    private void nextChunk(List<ChunkPos> chunks) {
        var depth = terminal.startY() + 1.0D - layerY();

        // The drill moves on: this chunk's containment comes down behind it.
        releaseFields();

        chunk++;
        layerY = Integer.MIN_VALUE;
        cursor = 0;
        verifying = false;
        rechecks = 0;
        sectionSkips = 0;
        bedrockFloorY = Integer.MIN_VALUE;
        refusedBlocks = 0;
        refusedHere.clear();
        carry = 0.0D;
        travelTicks = (int) Math.ceil(Math.max(0.0D, depth) / RISE_PER_TICK) + (int) Math.ceil(16.0D / TRAVEL_PER_TICK);

        if (chunk >= chunks.size()) {
            travelTicks = (int) Math.ceil(Math.max(0.0D, depth) / RISE_PER_TICK);
        }

        terminal.miningMoved();
    }

    private void finish() {
        releaseFields();
        finished = true;
        layerY = Integer.MIN_VALUE;
        terminal.miningFinished();
    }

    /**
     * Ocean or river, judged by the biome at the chunk's centre at sea level - one lookup per chunk. Deep, lukewarm,
     * frozen oceans and frozen rivers are all in vanilla's (and modded biomes') ocean/river tags.
     */
    private static boolean isOceanOrRiver(ServerLevel level, ChunkPos target) {
        var biome = level.getBiome(new BlockPos(target.getMiddleBlockX(), level.getSeaLevel(), target.getMiddleBlockZ()));

        return biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || biome.is(net.minecraft.tags.BiomeTags.IS_RIVER);
    }

    /**
     * The top of the highest structure piece reaching into this chunk's column, from the chunk's own structure
     * references - looked up once when a chunk starts, never per block.
     */
    /**
     * PRESERVE STRUCTURES: whether {@code at} is inside the box of any structure piece in its chunk (boxes looked up
     * once per chunk). Boxes are rectangular, so plain stone inside a box is kept too. With DRAIN LIQUIDS on, a plain
     * liquid block inside a box is still drained; the structure's own blocks stay.
     */
    private boolean preserved(ServerLevel level, BlockPos at, ChunkPos target, BlockState state) {
        if (terminal.settings().get(QuarrySettings.Option.PRESERVE_STRUCTURES) != 0) {
            return false;
        }

        if (
            state.getBlock() instanceof LiquidBlock
                && terminal.settings().get(QuarrySettings.Option.DRAIN_LIQUIDS) != DRAIN_OFF
        ) {
            return false;
        }

        for (var box : structureBoxes(level, target)) {
            if (box.isInside(at)) {
                return true;
            }
        }

        return false;
    }

    private ChunkPos structureBoxesChunk;

    private List<net.minecraft.world.level.levelgen.structure.BoundingBox> structureBoxes = List.of();

    private List<net.minecraft.world.level.levelgen.structure.BoundingBox> structureBoxes(ServerLevel level, ChunkPos target) {
        if (target.equals(structureBoxesChunk)) {
            return structureBoxes;
        }

        structureBoxesChunk = target;

        var column = new net.minecraft.world.level.levelgen.structure.BoundingBox(
            target.getMinBlockX(),
            level.getMinBuildHeight(),
            target.getMinBlockZ(),
            target.getMaxBlockX(),
            level.getMaxBuildHeight(),
            target.getMaxBlockZ()
        );
        var boxes = new java.util.ArrayList<net.minecraft.world.level.levelgen.structure.BoundingBox>();

        for (var start : level.structureManager().startsForStructure(target, structure -> true)) {
            for (var piece : start.getPieces()) {
                var box = piece.getBoundingBox();

                if (box.intersects(column)) {
                    boxes.add(box);
                }
            }
        }

        structureBoxes = boxes;
        return structureBoxes;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Saving
    // ------------------------------------------------------------------------------------------------------------

    CompoundTag save(HolderLookup.Provider registries) {
        var tag = new CompoundTag();

        tag.putInt("Chunk", chunk);
        tag.putInt("LayerY", layerY);
        tag.putInt("Cursor", cursor);
        tag.putBoolean("AreaCleared", areaCleared);
        tag.putBoolean("Verifying", verifying);
        tag.putInt("VerifyY", verifyY);
        tag.putInt("BedrockFloorY", bedrockFloorY);
        tag.putInt("VerifyCursor", verifyCursor);
        tag.putInt("Rechecks", rechecks);
        tag.putInt("ClearChunk", clearChunk);
        tag.putInt("ClearColumn", clearColumn);
        tag.putInt("Travel", travelTicks);
        tag.putBoolean("Finished", finished);
        tag.putInt("Mined", mined);
        tag.putLongArray("Fields", java.util.Arrays.copyOf(fields, fieldCount));
        tag.putLongArray("Clearing", java.util.Arrays.copyOf(clearing, clearingCount));

        if (!overflow.isEmpty()) {
            var list = new ListTag();

            for (var stack : overflow) {
                list.add(stack.save(registries));
            }

            tag.put("Overflow", list);
        }

        return tag;
    }

    void load(CompoundTag tag, HolderLookup.Provider registries) {
        chunk = tag.getInt("Chunk");
        layerY = tag.contains("LayerY") ? tag.getInt("LayerY") : Integer.MIN_VALUE;
        cursor = Math.clamp(tag.getInt("Cursor"), 0, LAYER - 1);
        // A save without this flag has its area swept once, then the dig carries on.
        areaCleared = tag.getBoolean("AreaCleared");
        verifying = tag.getBoolean("Verifying");
        verifyY = tag.getInt("VerifyY");
        bedrockFloorY = tag.contains("BedrockFloorY") ? tag.getInt("BedrockFloorY") : Integer.MIN_VALUE;
        verifyCursor = Math.clamp(tag.getInt("VerifyCursor"), 0, LAYER - 1);
        rechecks = tag.getInt("Rechecks");
        clearChunk = Math.max(0, tag.getInt("ClearChunk"));
        clearColumn = Math.clamp(tag.getInt("ClearColumn"), 0, LAYER - 1);
        travelTicks = tag.getInt("Travel");
        finished = tag.getBoolean("Finished");
        mined = tag.getInt("Mined");
        waterChunkIndex = -1;
        fields = tag.getLongArray("Fields");
        fieldCount = fields.length;
        clearing = tag.getLongArray("Clearing");
        clearingCount = clearing.length;
        structureBoxesChunk = null;
        overflow.clear();

        for (var entry : tag.getList("Overflow", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, entry).ifPresent(overflow::add);
        }
    }

    /** What the renderer needs, small: where the head is and how deep the cutter is. */
    void writeClient(CompoundTag tag) {
        tag.putInt("Chunk", chunk);
        tag.putInt("LayerY", layerY);
        tag.putBoolean("Finished", finished);
    }

    void readClient(CompoundTag tag) {
        chunk = tag.getInt("Chunk");
        layerY = tag.contains("LayerY") ? tag.getInt("LayerY") : Integer.MIN_VALUE;
        finished = tag.getBoolean("Finished");
    }
}
