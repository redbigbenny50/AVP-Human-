package com.human.common.gameplay.block;

import com.human.common.registry.init.HumanCauldronInteractions;
import com.human.common.registry.init.block.CoreBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.WorldlyContainerHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * A cauldron holding latex, filled by the tap. Once full it cures on random ticks (nothing stored per cauldron): before
 * {@link #CURED} a bucket or canister takes liquid latex; after, right-click (or a pipe or hopper underneath, like the
 * composter) takes a latex block and leaves it empty. Precipitation is {@link Biome.Precipitation#NONE} so rain never
 * tops it up.
 */
public class LatexCauldronBlock extends LayeredCauldronBlock implements WorldlyContainerHolder {

    /** False while it is still liquid and bucketable; true once it has set into a block. */
    public static final BooleanProperty CURED = BooleanProperty.create("cured");

    public static final float CURE_CHANCE_PER_RANDOM_TICK = 0.5F;

    public LatexCauldronBlock(Properties properties) {
        super(Biome.Precipitation.NONE, HumanCauldronInteractions.LATEX, properties);
        registerDefaultState(defaultBlockState().setValue(LEVEL, MIN_FILL_LEVEL).setValue(CURED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(CURED);
    }

    // No codec() override on purpose: LayeredCauldronBlock.codec() returns exactly MapCodec<LayeredCauldronBlock>, so a
    // subclass cannot narrow it. The inherited codec is only for datapack block definitions, never used here.

    @Override
    protected boolean isRandomlyTicking(@NotNull BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(
        @NotNull BlockState state,
        @NotNull ServerLevel level,
        @NotNull BlockPos pos,
        @NotNull RandomSource random
    ) {
        // Only a full cauldron sets; a part-filled one waits for the tap.
        if (state.getValue(CURED) || state.getValue(LEVEL) < MAX_FILL_LEVEL) {
            return;
        }

        if (random.nextFloat() >= CURE_CHANCE_PER_RANDOM_TICK) {
            return;
        }

        level.setBlockAndUpdate(pos, state.setValue(CURED, true));
    }

    /**
     * What a pipe or hopper under the cauldron sees: the latex block once cured, nothing before. Built fresh each look.
     */
    @Override
    public @NotNull WorldlyContainer getContainer(@NotNull BlockState state, @NotNull LevelAccessor level, @NotNull BlockPos pos) {
        return new Output(level, pos, state.getValue(CURED) ? new ItemStack(CoreBlocks.LATEX_BLOCK.get()) : ItemStack.EMPTY);
    }

    /** One slot, out of the bottom only. Taking the block empties the cauldron, as right-click does. */
    private static final class Output extends SimpleContainer implements WorldlyContainer {

        private static final int[] BOTTOM = { 0 };

        private static final int[] NONE = {};

        private final LevelAccessor level;

        private final BlockPos pos;

        /** Set once the cauldron has been emptied, so a second setChanged on the same view does nothing. */
        private boolean emptied;

        Output(LevelAccessor level, BlockPos pos, ItemStack stack) {
            super(stack);
            this.level = level;
            this.pos = pos.immutable();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
            return side == Direction.DOWN ? BOTTOM : NONE;
        }

        @Override
        public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, Direction side) {
            return false;
        }

        @Override
        public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction side) {
            return side == Direction.DOWN && stack.is(CoreBlocks.LATEX_BLOCK.get().asItem());
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (emptied || !isEmpty()) {
                return;
            }
            // Only a cauldron that is still cured is emptied: an older view must never wipe a refilled one.
            var now = level.getBlockState(pos);
            if (now.getBlock() instanceof LatexCauldronBlock && now.getValue(CURED)) {
                emptied = true;
                level.setBlock(pos, Blocks.CAULDRON.defaultBlockState(), 3);
                level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        }
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hitResult
    ) {
        if (!state.getValue(CURED)) {
            return InteractionResult.PASS;
        }

        if (!level.isClientSide) {
            popResource(level, pos, new ItemStack(CoreBlocks.LATEX_BLOCK.get()));
            level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
            level.playSound(null, pos, SoundEvents.WOOL_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
