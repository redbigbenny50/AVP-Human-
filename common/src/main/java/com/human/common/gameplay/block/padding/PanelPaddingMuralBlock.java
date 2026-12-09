package com.human.common.gameplay.block.padding;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Panel Padding that joins into a 3x3 Prometheus-style mural on walls, floors and ceilings. Each face shows the
 * mural of its own plane ({@link #PLANE_X}, {@link #PLANE_Y}, {@link #PLANE_Z}): 0 plain, or 1-9 for its piece,
 * {@code 1 + column + 3 * row}. A same-colour run tiles in threes from its lowest corner; leftovers stay plain.
 * Recomputed only on place/remove, writing only changed blocks without neighbour updates. Runs over
 * {@link #MAX_RUN} are left alone.
 */
public class PanelPaddingMuralBlock extends Block {

    public static final IntegerProperty PLANE_X = IntegerProperty.create("plane_x", 0, 9);

    public static final IntegerProperty PLANE_Y = IntegerProperty.create("plane_y", 0, 9);

    public static final IntegerProperty PLANE_Z = IntegerProperty.create("plane_z", 0, 9);

    /** 32 x 32 in one plane. */
    public static final int MAX_RUN = 1024;

    private static final Direction.Axis[] AXES = { Direction.Axis.X, Direction.Axis.Y, Direction.Axis.Z };

    public PanelPaddingMuralBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PLANE_X, 0).setValue(PLANE_Y, 0).setValue(PLANE_Z, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PLANE_X, PLANE_Y, PLANE_Z);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);

        // Our own piece changes are the same block: ignored, so rewriting pieces never re-triggers a join.
        if (level instanceof ServerLevel serverLevel && !state.is(oldState.getBlock())) {
            rejoin(serverLevel, pos, this);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, pos, newState, movedByPiston);

        if (level instanceof ServerLevel serverLevel && !state.is(newState.getBlock())) {
            rejoin(serverLevel, pos, this);
        }
    }

    /** The piece property for faces pointing along {@code normal}. */
    public static IntegerProperty planeProperty(Direction.Axis normal) {
        return switch (normal) {
            case X -> PLANE_X;
            case Y -> PLANE_Y;
            case Z -> PLANE_Z;
        };
    }

    /**
     * Re-joins every run touching {@code origin} in each of its three planes: the run it joined (placed), or each run
     * it was splitting or joining (removed; its in-plane neighbours seed the walk).
     */
    static void rejoin(ServerLevel level, BlockPos origin, Block block) {
        for (var normal : AXES) {
            var walked = new HashSet<BlockPos>();

            for (var seed : seeds(origin, normal)) {
                if (walked.contains(seed) || !isMural(level, seed, block)) {
                    continue;
                }

                var run = walk(level, seed, block, normal);
                walked.addAll(run);

                if (run.size() < MAX_RUN) {
                    tile(level, run, normal);
                }
            }
        }
    }

    private static BlockPos[] seeds(BlockPos origin, Direction.Axis normal) {
        var u = uAxis(normal);
        var v = vAxis(normal);

        return new BlockPos[] {
            origin,
            origin.relative(u, 1),
            origin.relative(u, -1),
            origin.relative(v, 1),
            origin.relative(v, -1)
        };
    }

    /** Every same-colour mural block connected to {@code seed} side by side in this plane, up to MAX_RUN. */
    private static Set<BlockPos> walk(ServerLevel level, BlockPos seed, Block block, Direction.Axis normal) {
        var run = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();
        var u = uAxis(normal);
        var v = vAxis(normal);
        run.add(seed.immutable());
        queue.add(seed.immutable());

        while (!queue.isEmpty() && run.size() < MAX_RUN) {
            var pos = queue.poll();

            for (var next : new BlockPos[] { pos.relative(u, 1), pos.relative(u, -1), pos.relative(v, 1), pos.relative(v, -1) }) {
                if (!run.contains(next) && isMural(level, next, block)) {
                    run.add(next);
                    queue.add(next);
                }
            }
        }

        return run;
    }

    /** Counts the run in threes from its corner and gives every block its piece (0 outside a complete 3x3). */
    private static void tile(ServerLevel level, Set<BlockPos> run, Direction.Axis normal) {
        var u = uAxis(normal);
        var v = vAxis(normal);
        var minU = Integer.MAX_VALUE;
        var minV = Integer.MAX_VALUE;

        for (var pos : run) {
            minU = Math.min(minU, pos.get(u));
            minV = Math.min(minV, pos.get(v));
        }

        var property = planeProperty(normal);

        for (var pos : run) {
            var du = pos.get(u) - minU;
            var dv = pos.get(v) - minV;
            var piece = 0;

            if (wholeTile(run, pos, u, v, du % 3, dv % 3)) {
                piece = 1 + du % 3 + 3 * (dv % 3);
            }

            var state = level.getBlockState(pos);

            if (state.getValue(property) != piece) {
                level.setBlock(pos, state.setValue(property, piece), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    private static boolean wholeTile(Set<BlockPos> run, BlockPos pos, Direction.Axis u, Direction.Axis v, int col, int row) {
        var corner = pos.relative(u, -col).relative(v, -row);

        for (var i = 0; i < 3; i++) {
            for (var j = 0; j < 3; j++) {
                if (!run.contains(corner.relative(u, i).relative(v, j))) {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean isMural(ServerLevel level, BlockPos pos, Block block) {
        return level.isLoaded(pos) && level.getBlockState(pos).is(block);
    }

    /** The plane's first axis: Z for walls facing east/west, X otherwise. */
    static Direction.Axis uAxis(Direction.Axis normal) {
        return normal == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
    }

    /** The plane's second axis: Z for floors and ceilings, Y (up) for walls. */
    static Direction.Axis vAxis(Direction.Axis normal) {
        return normal == Direction.Axis.Y ? Direction.Axis.Z : Direction.Axis.Y;
    }
}
