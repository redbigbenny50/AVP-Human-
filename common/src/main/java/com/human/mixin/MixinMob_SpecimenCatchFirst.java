package com.human.mixin;

import com.human.common.gameplay.aquarium.SpecimenNetItem;
import com.human.common.gameplay.cosmetic.SpecimenJarItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A specimen jar or Specimen Net used on a mob catches it before the mob's own right-click runs; otherwise an allay
 * would take the jar or net as a gift. If the jar or net does nothing, the mob's right-click runs as before.
 */
@Mixin(Mob.class)
public abstract class MixinMob_SpecimenCatchFirst {

    @Inject(method = "interact", at = @At("HEAD"), cancellable = true)
    private void avp_human$catchFirst(Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        var stack = player.getItemInHand(hand);

        if (stack.getItem() instanceof SpecimenJarItem || stack.getItem() instanceof SpecimenNetItem) {
            var result = stack.interactLivingEntity(player, (Mob) (Object) this, hand);

            if (result.consumesAction()) {
                cir.setReturnValue(result);
            }
        }
    }
}
