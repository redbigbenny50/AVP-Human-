package com.human.common.gameplay.quarry;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/**
 * Where a quarry terminal may stand, shared by the block and the placement hologram so they never disagree. The
 * terminal's back row sits against the frame ring one block outside the chunk, so the block
 * {@link #AREA_OFFSET} behind the core must be the first block of a chunk; otherwise the player is told how far to
 * move.
 */
public final class QuarryPlacement {

    /** How far behind the core the first block of the work area is. */
    public static final int AREA_OFFSET = 3;

    private QuarryPlacement() {}

    /**
     * @param fits      all six spaces are free and nobody is standing in them
     * @param shift     blocks to move toward the chunk (positive) or away (negative); 0 = at an edge
     * @param areaChunk the chunk the quarry would start from (only meaningful when {@code shift == 0})
     */
    public record Result(
        boolean fits,
        int shift,
        ChunkPos areaChunk
    ) {

        public boolean ok() {
            return fits && shift == 0;
        }
    }

    /** @param placing the terminal block's state, used to test whether anyone is standing in each space */
    public static Result check(Level level, BlockPos core, Direction facing, BlockState placing, @Nullable BlockPlaceContext context) {
        var fits = true;

        for (var part : QuarryTerminalPart.values()) {
            var pos = part.fromCore(core, facing);
            var state = level.getBlockState(pos);
            var replaceable = context != null ? state.canBeReplaced(context) : state.canBeReplaced();

            if (
                !replaceable || !level.getWorldBorder().isWithinBounds(pos) || pos.getY() >= level.getMaxBuildHeight() || pos.getY() < level
                    .getMinBuildHeight()
            ) {
                fits = false;
                break;
            }

            // Nobody standing in the space: a part placed into a player or mob would trap them.
            if (!level.isUnobstructed(placing, pos, CollisionContext.empty())) {
                fits = false;
                break;
            }
        }

        var back = facing.getOpposite();
        var first = core.relative(back, AREA_OFFSET);

        return new Result(fits, shiftToEdge(first, back), new ChunkPos(first));
    }

    /**
     * Blocks the terminal must move along {@code back} so {@code first} becomes a chunk's first block seen from
     * outside (0th when back points south/east, 15th when north/west). The smaller of the two moves.
     */
    static int shiftToEdge(BlockPos first, Direction back) {
        var coordinate = back.getAxis() == Direction.Axis.X ? first.getX() : first.getZ();
        var positive = back.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        var inChunk = coordinate & 15;
        // Distance (in the back direction) to the next coordinate that is a chunk's first block from this side.
        var forward = positive ? (16 - inChunk) & 15 : (inChunk - 15 + 16) & 15;

        // forward = 0 means already there. Otherwise moving back 'forward' blocks, or toward the player 16 - forward.
        if (forward == 0) {
            return 0;
        }

        return forward <= 8 ? forward : forward - 16;
    }
}
