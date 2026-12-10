package com.human.common.gameplay.explosion.nuke;

import com.blib.api.common.server.v1.ServerScheduler;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Empties the water out of a finished crater so the sea does not hide it: clears every water block in the cylinder
 * above the crater floor. Each column's top comes from the {@code MOTION_BLOCKING} heightmap, so dry columns cost
 * almost nothing. Budgeted across ticks, after the blast. Water outside the radius may seep back.
 */
public class NuclearCraterDrainer {

    /** Columns drained per cycle (a cycle runs about every 50 ms). Each is a heightmap lookup plus a short scan. */
    private static final int COLUMNS_PER_CYCLE = 256;

    private static final int BLOCK_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;

    private final List<BlockPos> columns;

    private final int floorY;

    private int index = 0;

    /** This drain's entry in the saved data, dropped when it finishes; a reload restarts what is left there. */
    private final java.util.UUID id;

    private NuclearCraterDrainer(ServerLevel level, List<BlockPos> columns, int floorY, java.util.UUID id) {
        this.level = level;
        this.columns = columns;
        this.floorY = floorY;
        this.id = id;
    }

    /**
     * Begins draining the cylinder of radius {@code radius} centred on {@code center}, from {@code depth} blocks below
     * the centre upward.
     */
    public static void drain(ServerLevel level, BlockPos center, int radius, int depth) {
        var id = java.util.UUID.randomUUID();
        NuclearExplosionSavedData.get(level).recordDrain(id, center, radius, depth);
        drain(level, center, radius, depth, id);
    }

    /** Restarts a drain a reload interrupted (from {@code NuclearExplosionUtil.resumeUnfinishedExplosions}). */
    public static void resume(ServerLevel level, NuclearExplosionSavedData.PendingDrain drain) {
        drain(level, drain.center(), drain.radius(), drain.depth(), drain.id());
    }

    private static void drain(ServerLevel level, BlockPos center, int radius, int depth, java.util.UUID id) {
        var radiusSquared = radius * radius;
        var columns = new ArrayList<BlockPos>();

        for (var dx = -radius; dx <= radius; dx++) {
            for (var dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > radiusSquared) {
                    continue;
                }

                columns.add(new BlockPos(center.getX() + dx, 0, center.getZ() + dz));
            }
        }

        var floorY = Math.max(level.getMinBuildHeight(), center.getY() - depth);

        new NuclearCraterDrainer(level, columns, floorY, id).scheduleNextCycle();
    }

    private void scheduleNextCycle() {
        ServerScheduler.schedule(this::processCycle, Duration.ofMillis(50));
    }

    private void processCycle() {
        var limit = Math.min(index + COLUMNS_PER_CYCLE, columns.size());
        var cursor = new BlockPos.MutableBlockPos();

        for (; index < limit; index++) {
            var column = columns.get(index);
            var topY = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());

            for (var y = floorY; y <= topY; y++) {
                cursor.set(column.getX(), y, column.getZ());

                if (level.getFluidState(cursor).isEmpty()) {
                    continue;
                }

                var state = level.getBlockState(cursor);

                if (state.hasProperty(BlockStateProperties.WATERLOGGED)) {
                    // Drain the block rather than destroying it: a waterlogged fence is still a fence.
                    if (state.getValue(BlockStateProperties.WATERLOGGED)) {
                        level.setBlock(cursor, state.setValue(BlockStateProperties.WATERLOGGED, false), BLOCK_FLAGS);
                    }

                    continue;
                }

                if (
                    state.getFluidState().getType() == Fluids.WATER
                        || state.getFluidState().getType() == Fluids.FLOWING_WATER
                ) {
                    level.setBlock(cursor, Blocks.AIR.defaultBlockState(), BLOCK_FLAGS);
                }
            }
        }

        if (index < columns.size()) {
            scheduleNextCycle();
        } else {
            NuclearExplosionSavedData.get(level).forgetDrain(id);
        }
    }
}
