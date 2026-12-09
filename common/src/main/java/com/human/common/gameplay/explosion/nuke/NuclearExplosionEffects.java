package com.human.common.gameplay.explosion.nuke;

import com.blib.api.common.explosion.v1.Explosion;
import com.human.common.registry.init.block.CoreBlocks;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;

/**
 * Applies the nuke's terrain transformation and particles to one sampled block. Runs about a million times per
 * detonation: the geometry is resolved once, interior blocks skip neighbour shape updates ({@link #blockFlagsFor}), and
 * particles are batched per cell and culled away from players ({@link #queueParticles}). The fallout biome is handled
 * by {@link NuclearFalloutSpreader}.
 */
public class NuclearExplosionEffects {

    /**
     * At or beyond this normalised distance is the transformed outer band: the crater's visible rim, and the only place
     * a surviving neighbour can need a shape update.
     */
    private static final double TRANSFORM_BAND_DISTANCE = 0.98;

    private static final double SCORCH_BAND_DISTANCE = 0.75;

    /**
     * Particles are grouped into cubes this many blocks on a side, one packet per cube per cycle: small enough to
     * follow the blast front, large enough to keep packets in the hundreds.
     */
    private static final int PARTICLE_CELL_SIZE = 8;

    private static final int PARTICLE_CELL_SHIFT = 3;

    private static final double PARTICLE_SPREAD = PARTICLE_CELL_SIZE / 2.0;

    /**
     * A player must be within this distance of a particle cell for it to be sent: the game's 32-block particle limit
     * plus slack for the cell's half-diagonal and emission spread.
     */
    private static final double PARTICLE_CULL_DISTANCE = 48.0;

    private static final double PARTICLE_CULL_DISTANCE_SQUARED = PARTICLE_CULL_DISTANCE * PARTICLE_CULL_DISTANCE;

    /** Safety valve: flush early if a cycle touches this many distinct cells. */
    private static final int MAX_PENDING_PARTICLE_CELLS = 4096;

    /** Particle cell key to the number of blocks that landed in it this cycle. */
    private final Long2IntMap pendingParticleCells = new Long2IntOpenHashMap();

    private double[] nearbyPlayerPositions = null;

    private boolean geometryResolved = false;

    private int centerX;

    private int centerY;

    private int centerZ;

    private int radiusX;

    private int radiusZ;

    private int radiusYUp;

    private int radiusYDown;

    private double yScaleFactor;

    /**
     * Called at the start of every explosion cycle: flushes the previous cycle's batch and re-reads player positions
     * for culling.
     */
    public void beginCycle(ServerLevel level) {
        flushParticles(level);
        nearbyPlayerPositions = null;
    }

    /** Called at the end of every explosion cycle so the last batch is never left unsent. */
    public void flushParticles(ServerLevel level) {
        if (pendingParticleCells.isEmpty()) {
            return;
        }

        for (var entry : pendingParticleCells.long2IntEntrySet()) {
            var key = entry.getLongKey();
            var count = entry.getIntValue();

            var x = BlockPos.getX(key) * PARTICLE_CELL_SIZE + PARTICLE_SPREAD;
            var y = BlockPos.getY(key) * PARTICLE_CELL_SIZE + PARTICLE_SPREAD;
            var z = BlockPos.getZ(key) * PARTICLE_CELL_SIZE + PARTICLE_SPREAD;

            emit(level, ParticleTypes.FLASH, x, y, z, count);
            emit(level, ParticleTypes.SMOKE, x, y, z, count);
        }

        pendingParticleCells.clear();
    }

    private void emit(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count) {
        level.sendParticles(particle, x, y, z, count, PARTICLE_SPREAD, PARTICLE_SPREAD, PARTICLE_SPREAD, 0.0);
    }

    public void apply(Explosion explosion, BlockPos pos) {
        var level = explosion.level();

        resolveGeometry(explosion);

        var x = pos.getX() - centerX;
        var y = pos.getY() - centerY;
        var z = pos.getZ() - centerZ;

        // Same normalisation ExplosionUtil performs, computed from the cached radii so the config is not
        // walked once per block. The vertical term is scaled to balance vertical against horizontal edges.
        var horizontalDistance = (double) (x * x) / (radiusX * radiusX) + (double) (z * z) / (radiusZ * radiusZ);
        var verticalRadius = y < 0 ? radiusYDown : radiusYUp;
        var verticalDistance = (double) (y * y) / (verticalRadius * verticalRadius) * yScaleFactor;
        var distance = horizontalDistance + verticalDistance;

        var flags = blockFlagsFor(distance);
        var rand = level.random.nextFloat();
        var blockState = level.getBlockState(pos);

        if (distance > TRANSFORM_BAND_DISTANCE) {

            Block transformedBlock;

            if (rand > horizontalDistance) {
                transformedBlock = Blocks.BLACKSTONE;
            } else {
                // The rim conversions live in data-pack JSON (data/<ns>/avp_human/nuke_conversions/), so other mods'
                // blocks can be added. Anything unlisted becomes basalt.
                transformedBlock = NukeConversions.convert(blockState, level.random);
            }

            // Only into open space: the block above a rim block can sit outside the blast (a chest, a log, a wall).
            if (
                blockState.isSolidRender(level, pos)
                    && level.getRandom().nextInt(10) < 2
                    && level.getBlockState(pos.above()).canBeReplaced()
            ) {
                level.setBlock(
                    pos.above(),
                    CoreBlocks.ASH_BLOCK.get().defaultBlockState().setValue(SnowLayerBlock.LAYERS, 1),
                    flags
                );
            }
            level.setBlock(pos, transformedBlock.defaultBlockState(), flags);
        } else if (distance > SCORCH_BAND_DISTANCE) {
            if (rand > horizontalDistance) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
            } else {
                level.setBlock(pos, Blocks.FIRE.defaultBlockState(), flags);
            }
        } else {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), flags);
        }

        queueParticles(level, pos);
    }

    /**
     * Inside the blast nothing survives to need a neighbour shape update, so the interior uses
     * {@code UPDATE_KNOWN_SHAPE}, saving millions of update passes. The outermost band keeps the normal flags, since
     * that is where untouched blocks meet transformed ones.
     */
    private int blockFlagsFor(double distance) {
        var flags = Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS;

        return distance > TRANSFORM_BAND_DISTANCE ? flags : flags | Block.UPDATE_KNOWN_SHAPE;
    }

    /**
     * Adds this block to its particle cell instead of sending packets for it. Cells away from players are dropped
     * before any packet is built; the rest are sent once per cycle with the block count as the particle count.
     */
    private void queueParticles(ServerLevel level, BlockPos pos) {
        if (!isAnyPlayerNear(level, pos)) {
            return;
        }

        var key = BlockPos.asLong(
            pos.getX() >> PARTICLE_CELL_SHIFT,
            pos.getY() >> PARTICLE_CELL_SHIFT,
            pos.getZ() >> PARTICLE_CELL_SHIFT
        );

        pendingParticleCells.put(key, pendingParticleCells.get(key) + 1);

        if (pendingParticleCells.size() >= MAX_PENDING_PARTICLE_CELLS) {
            flushParticles(level);
        }
    }

    private boolean isAnyPlayerNear(ServerLevel level, BlockPos pos) {
        var positions = nearbyPlayerPositions;

        if (positions == null) {
            var players = level.players();

            positions = new double[players.size() * 3];

            for (var i = 0; i < players.size(); i++) {
                var player = players.get(i);

                positions[i * 3] = player.getX();
                positions[i * 3 + 1] = player.getY();
                positions[i * 3 + 2] = player.getZ();
            }

            nearbyPlayerPositions = positions;
        }

        for (var i = 0; i < positions.length; i += 3) {
            var dx = positions[i] - pos.getX();
            var dy = positions[i + 1] - pos.getY();
            var dz = positions[i + 2] - pos.getZ();

            if (dx * dx + dy * dy + dz * dz <= PARTICLE_CULL_DISTANCE_SQUARED) {
                return true;
            }
        }

        return false;
    }

    private void resolveGeometry(Explosion explosion) {
        if (geometryResolved) {
            return;
        }

        var config = explosion.config();
        var centerPos = config.centerBlockPosition();

        centerX = centerPos.getX();
        centerY = centerPos.getY();
        centerZ = centerPos.getZ();

        radiusX = config.largestRadius(Direction.Axis.X);
        radiusZ = config.largestRadius(Direction.Axis.Z);
        radiusYDown = config.radius(Direction.DOWN);
        radiusYUp = config.radius(Direction.UP);

        // Scale Y contribution to better balance vertical vs horizontal edge checks
        yScaleFactor = (radiusX + radiusZ) / 2.0 / Math.max(radiusYUp, radiusYDown);

        geometryResolved = true;
    }
}
