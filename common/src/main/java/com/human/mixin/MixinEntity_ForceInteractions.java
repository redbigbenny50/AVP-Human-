package com.human.mixin;

import com.human.common.gameplay.item.GeneReaderItem;
import com.human.common.gameplay.item.SyringeItem;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class MixinEntity_ForceInteractions {

    @Inject(at = @At("HEAD"), method = "interact", cancellable = true)
    public void avp_human$interact(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        var self = Entity.class.cast(this);

        var itemstack = player.getItemInHand(hand);

        if (self instanceof LivingEntity livingSelf) {

            // Both sides must give the same answer. Species gene data is server-only, so any living target is claimed
            // on both sides and the server decides (SyringeItem.interact reports "no genetic data" itself); otherwise
            // the client fell through to the item's use() and one click ran two actions.
            if (avp_human$syringeCheck(itemstack) || avp_human$geneReaderCheck(itemstack)) {
                var item = itemstack.getItem();

                // Genes can't be extracted from arena mobs: avp_predator tags them with the plain entity tag avp_arena
                // (read as a string, so nothing of avp_predator is needed).
                if (!livingSelf.level().isClientSide && livingSelf.getTags().contains("avp_arena")) {
                    player.displayClientMessage(
                        net.minecraft.network.chat.Component.translatableWithFallback(
                            "message.avp_human.arena_no_genes",
                            "Genes can't be taken from arena mobs"
                        ).withStyle(net.minecraft.ChatFormatting.RED),
                        true
                    );
                } else if (!livingSelf.level().isClientSide) {
                    if (item instanceof SyringeItem) {
                        SyringeItem.interact(itemstack, player, livingSelf, hand);
                    } else if (item instanceof GeneReaderItem) {
                        GeneReaderItem.interact(itemstack, player, livingSelf, hand);
                    }
                }

                cir.setReturnValue(InteractionResult.sidedSuccess(self.level().isClientSide));
            }
        }
    }

    @Unique
    private static boolean avp_human$syringeCheck(ItemStack itemstack) {
        return itemstack.is(HumanItems.SYRINGE.get());
    }

    @Unique
    private static boolean avp_human$geneReaderCheck(ItemStack itemstack) {
        return itemstack.is(HumanItems.GENE_READER.get());
    }
}
