package com.human.common.gameplay.block.entity;

import com.human.common.gameplay.block.LatexCauldronBlock;
import com.human.common.registry.init.HumanBlockEntityTypes;
import com.human.common.registry.init.block.CoreBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * The latex tap: a flat {@value #TICKS_PER_DRIP}-tick counter per cauldron level (a cauldron fills in 6 minutes), not
 * random ticks, so throughput is exact and plannable. It drips into the first non-air block up to {@value #MAX_DROP}
 * below if that is a cauldron; with none, the timer holds and nothing is wasted.
 */
public class LatexTapBlockEntity extends BlockEntity {

    /** 120 seconds per level. */
    public static final int TICKS_PER_DRIP = 2400;

    public static final int MAX_DROP = 8;

    private int dripTimer;

    /**
     * The cauldron below is looked for once a second, not every tick: it only changes when a player places or breaks
     * one.
     */
    private static final int CAULDRON_CHECK_INTERVAL_TICKS = 20;

    private int cauldronCheckCooldown;

    private boolean hasCauldron;

    public LatexTapBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.LATEX_TAP.get(), pos, state);
    }

    public void serverTick(Level level, BlockPos pos, BlockState state) {
        if (--cauldronCheckCooldown <= 0) {
            cauldronCheckCooldown = CAULDRON_CHECK_INTERVAL_TICKS;
            hasCauldron = findCauldron(level, pos) != null;
        }

        // No cauldron: hold the timer rather than spend it.
        if (!hasCauldron) {
            return;
        }

        if (++dripTimer < TICKS_PER_DRIP) {
            return;
        }

        // Looked up again at the moment of filling: the cauldron may have been broken or swapped since the last check.
        var cauldron = findCauldron(level, pos);
        if (cauldron == null) {
            hasCauldron = false;
            dripTimer = TICKS_PER_DRIP - 1; // fills the moment a cauldron is back
            return;
        }

        dripTimer = 0;
        fill(level, cauldron);
        setChanged();
    }

    /** The first non-air block below, if it is a cauldron that can still take latex. */
    private static BlockPos findCauldron(Level level, BlockPos pos) {
        for (var drop = 1; drop <= MAX_DROP; drop++) {
            var below = pos.below(drop);
            var state = level.getBlockState(below);

            if (state.isAir()) {
                continue;
            }

            return canAccept(state) ? below : null;
        }

        return null;
    }

    private static boolean canAccept(BlockState state) {
        if (state.is(Blocks.CAULDRON)) {
            return true;
        }

        // A latex cauldron takes more only while it is still liquid and not yet full.
        return state.getBlock() instanceof LatexCauldronBlock
            && !state.getValue(LatexCauldronBlock.CURED)
            && state.getValue(LayeredCauldronBlock.LEVEL) < LayeredCauldronBlock.MAX_FILL_LEVEL;
    }

    private static void fill(Level level, BlockPos cauldron) {
        var state = level.getBlockState(cauldron);

        if (state.is(Blocks.CAULDRON)) {
            level.setBlockAndUpdate(
                cauldron,
                CoreBlocks.LATEX_CAULDRON.get()
                    .defaultBlockState()
                    .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MIN_FILL_LEVEL)
                    .setValue(LatexCauldronBlock.CURED, false)
            );
            return;
        }

        level.setBlockAndUpdate(
            cauldron,
            state.setValue(LayeredCauldronBlock.LEVEL, state.getValue(LayeredCauldronBlock.LEVEL) + 1)
        );
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        dripTimer = tag.getInt("DripTimer");
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("DripTimer", dripTimer);
    }
}
