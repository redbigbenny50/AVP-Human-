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
 * Buckets in and out of a latex cauldron, so liquid latex can be bucketed before it hardens.
 * <p>
 * Call {@link #initialize()} from mod init: it also registers into the empty cauldron's map so a latex bucket can be
 * poured in. Without it the bucket silently does nothing. Emptying is refused once the latex has cured.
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

                // ItemUtils, like vanilla's buckets: one latex bucket becomes one empty bucket, and creative keeps its
                // bucket.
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
                // ItemUtils takes one empty bucket and puts the latex bucket in the inventory (or drops it), leaving
                // the rest of the stack, as vanilla does for water and lava. Creative adds a latex bucket and keeps the
                // empty one.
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
