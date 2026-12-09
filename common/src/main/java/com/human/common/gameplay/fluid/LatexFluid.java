package com.human.common.gameplay.fluid;

import com.human.common.registry.init.HumanFluids;
import com.human.common.registry.init.block.CoreBlocks;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.jetbrains.annotations.NotNull;

/**
 * Liquid latex: spreads like lava, flows slowly, and never forms new sources (it is a tapped resource). With
 * {@value #SLOPE_FIND_DISTANCE} spread and {@value #DROP_OFF} drop-off a puddle reaches about 3 blocks;
 * {@value #TICK_DELAY} ticks makes it 6x slower than water, which also keeps big spills cheap. Hardening lives in
 * {@link com.human.common.gameplay.block.LatexLiquidBlock}, so flowing blocks need no random ticks.
 */
public abstract class LatexFluid extends FlowingFluid {

    public static final int SLOPE_FIND_DISTANCE = 3;

    public static final int DROP_OFF = 2;

    /** Water is 5, overworld lava 30 (10 in the Nether). */
    public static final int TICK_DELAY = 30;

    private static final float EXPLOSION_RESISTANCE = 100.0F;

    @Override
    public @NotNull Fluid getFlowing() {
        return HumanFluids.FLOWING_LATEX.get();
    }

    @Override
    public @NotNull Fluid getSource() {
        return HumanFluids.LATEX.get();
    }

    @Override
    public @NotNull Item getBucket() {
        return HumanItems.LATEX_BUCKET.get();
    }

    @Override
    protected void beforeDestroyingBlock(@NotNull LevelAccessor level, @NotNull BlockPos pos, @NotNull BlockState state) {
        var blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;

        net.minecraft.world.level.block.Block.dropResources(state, level, pos, blockEntity);
    }

    @Override
    public int getSlopeFindDistance(@NotNull LevelReader level) {
        return SLOPE_FIND_DISTANCE;
    }

    @Override
    public int getDropOff(@NotNull LevelReader level) {
        return DROP_OFF;
    }

    @Override
    public @NotNull BlockState createLegacyBlock(@NotNull FluidState state) {
        return CoreBlocks.LATEX.get()
            .defaultBlockState()
            .setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL, getLegacyLevel(state));
    }

    @Override
    public boolean isSame(@NotNull Fluid fluid) {
        return fluid == HumanFluids.LATEX.get() || fluid == HumanFluids.FLOWING_LATEX.get();
    }

    @Override
    public boolean canBeReplacedWith(
        @NotNull FluidState fluidState,
        @NotNull BlockGetter blockReader,
        @NotNull BlockPos pos,
        @NotNull Fluid fluid,
        @NotNull Direction direction
    ) {
        // Anything else washes latex away; latex never displaces another fluid.
        return !isSame(fluid);
    }

    @Override
    public int getTickDelay(@NotNull LevelReader level) {
        return TICK_DELAY;
    }

    @Override
    protected boolean canConvertToSource(@NotNull Level level) {
        return false;
    }

    @Override
    protected float getExplosionResistance() {
        return EXPLOSION_RESISTANCE;
    }

    public static class Flowing extends LatexFluid {

        @Override
        protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
            super.createFluidStateDefinition(builder);
            builder.add(LEVEL);
        }

        @Override
        public int getAmount(@NotNull FluidState state) {
            return state.getValue(LEVEL);
        }

        @Override
        public boolean isSource(@NotNull FluidState state) {
            return false;
        }
    }

    public static class Source extends LatexFluid {

        @Override
        public int getAmount(@NotNull FluidState state) {
            return 8;
        }

        @Override
        public boolean isSource(@NotNull FluidState state) {
            return true;
        }
    }
}
