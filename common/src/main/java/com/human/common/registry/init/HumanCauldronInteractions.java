package com.human.common.registry.init;

import com.human.common.gameplay.block.LatexCauldronBlock;
import com.human.common.registry.init.block.CoreBlocks;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;

/**
 * Buckets in and out of a latex cauldron. [stated] Sep 24: "if you attach a liquid pipe to it or bucket the liquid
 * before it hardens into a block you get liquid latex."
 * <p>
 * ⚠⚠ CALL {@link #initialize()} FROM MOD INIT. Vanilla's interaction maps are a plain static map populated at class
 * load; ours is built here and registered into the EMPTY cauldron's map so a latex bucket can be poured into a plain
 * cauldron. Miss this call and the block still exists and still cures - it just cannot be filled or emptied by hand,
 * which reads as "the bucket does nothing" rather than as a missing registration.
 * </p>
 * <p>
 * ⚠ Emptying is refused once the latex has CURED. By then it is a solid block, and the right-click on the cauldron
 * hands it over instead.
 * </p>
 */
public final class HumanCauldronInteractions {

    /** The interactions a latex-filled cauldron itself offers. */
    public static final CauldronInteraction.InteractionMap LATEX = CauldronInteraction.newInteractionMap("latex");

    private HumanCauldronInteractions() {}

    public static void initialize() {
        // Pouring a latex bucket into an EMPTY vanilla cauldron turns it into a full latex cauldron.
        CauldronInteraction.EMPTY.map().put(HumanItems.LATEX_BUCKET.get(), (state, level, pos, player, hand, stack) -> {
            if (!level.isClientSide) {
                var item = stack.getItem();

                // Nov 24 - ItemUtils, like vanilla's buckets: one bucket of latex becomes one empty bucket, whatever
                // else
                // is in the hand, and creative keeps its bucket.
                if (!player.isCreative() && ItemStack.isSameItem(stack, new ItemStack(item))) {
                    player.setItemInHand(
                        hand,
                        net.minecraft.world.item.ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET))
                    );
                }
                player.awardStat(net.minecraft.stats.Stats.FILL_CAULDRON);
                level.setBlockAndUpdate(
                    pos,
                    CoreBlocks.LATEX_CAULDRON.get()
                        .defaultBlockState()
                        .setValue(LayeredCauldronBlock.LEVEL, LayeredCauldronBlock.MAX_FILL_LEVEL)
                        .setValue(LatexCauldronBlock.CURED, false)
                );
                level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });

        // Taking liquid latex back out with an empty bucket - only while it is still liquid, and only when full.
        LATEX.map().put(Items.BUCKET, (state, level, pos, player, hand, stack) -> {
            if (
                state.getValue(LatexCauldronBlock.CURED)
                    || state.getValue(LayeredCauldronBlock.LEVEL) < LayeredCauldronBlock.MAX_FILL_LEVEL
            ) {
                return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
            }

            if (!level.isClientSide) {
                // 🚨 Nov 24 BUG FIX - [stated] "when picking up latex out of a couldron ... it eats a full stack of
                // buckets." The whole stack in the hand was REPLACED by one latex bucket. ItemUtils takes one empty
                // bucket, puts the latex bucket in the inventory (or drops it if full), and leaves the rest - exactly
                // what vanilla does for water and lava. In creative it adds a latex bucket and keeps the empty one.
                player.setItemInHand(
                    hand,
                    net.minecraft.world.item.ItemUtils.createFilledResult(stack, player, new ItemStack(HumanItems.LATEX_BUCKET.get()))
                );

                player.awardStat(net.minecraft.stats.Stats.USE_CAULDRON);
                level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
                level.playSound(null, pos, SoundEvents.BUCKET_FILL, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 1.0F);
            }

            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
    }
}
