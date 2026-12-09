package com.human.common.gameplay.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Fallout ash, layered like snow, but an unsupported layer crumbles away silently instead of dropping an item. A nuke
 * undermines ash everywhere, and vanilla's air-from-updateShape path would litter the zone with item entities. So an
 * unsupported layer schedules itself and is cleared next tick with {@code removeBlock}, which drops nothing. Mining ash
 * by hand still yields the block through the loot table.
 */
public class AshBlock extends SnowLayerBlock {

    private static final int CRUMBLE_DELAY_IN_TICKS = 1;

    public AshBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected @NotNull BlockState updateShape(
        @NotNull BlockState state,
        @NotNull Direction direction,
        @NotNull BlockState neighborState,
        @NotNull LevelAccessor level,
        @NotNull BlockPos pos,
        @NotNull BlockPos neighborPos
    ) {
        if (!state.canSurvive(level, pos)) {
            // Deliberately NOT returning air here: that is the branch that drops the item. Hold the state and let the
            // scheduled tick below clear it quietly instead.
            level.scheduleTick(pos, this, CRUMBLE_DELAY_IN_TICKS);
            return state;
        }

        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected void tick(
        @NotNull BlockState state,
        @NotNull ServerLevel level,
        @NotNull BlockPos pos,
        @NotNull RandomSource random
    ) {
        // Re-checked rather than assumed: support may have been restored in the tick since this was scheduled.
        if (!state.canSurvive(level, pos)) {
            level.removeBlock(pos, false);
            return;
        }

        super.tick(state, level, pos, random);
    }
}
