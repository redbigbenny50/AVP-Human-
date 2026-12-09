package com.human.mixin;

import com.human.common.gameplay.harvest.HarvestGenes;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Harvest genes: a bucket, bowl or shears used on a mob with the matching action gene. Runs in {@code Entity.interact},
 * before the mob's own interaction. Both sides answer alike: the client claims the click from the synced tool flag, the
 * server decides from the genes; otherwise the bucket's own use would scoop fluid behind the mob.
 */
@Mixin(Entity.class)
public abstract class MixinEntity_HarvestGenes {

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void avp_human$harvestGenes(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (!((Object) this instanceof LivingEntity target) || !target.isAlive()) {
            return;
        }

        var tool = HarvestGenes.Tool.of(player.getItemInHand(hand));

        if (tool == null) {
            return;
        }

        if (target.level().isClientSide) {
            if ((HarvestGenes.syncedMask(target) & tool.bit) != 0) {
                cir.setReturnValue(InteractionResult.SUCCESS);
            }
            return;
        }

        if (HarvestGenes.interact(player, hand, target, tool)) {
            cir.setReturnValue(InteractionResult.CONSUME);
        }
    }
}
