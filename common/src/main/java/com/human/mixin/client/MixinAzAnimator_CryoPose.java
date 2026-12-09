package com.human.mixin.client;

import com.blib.api.client.animation.v1.animator.AzAnimator;
import com.human.client.render.cryo.CryoDisplay;
import com.human.client.render.cryo.CryoPose;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Holds a frozen xenomorph in its molt pose. Each avp_alien animator picks its clips every frame in
 * {@code setCustomAnimations}, so a pose set from outside would be overwritten. {@code animate} is where every
 * animator's override is called from, so a cryo display copy is redirected there to {@link CryoPose} instead.
 */
@Mixin(value = AzAnimator.class, remap = false)
public abstract class MixinAzAnimator_CryoPose {

    @Redirect(
        method = "animate(Ljava/lang/Object;FZ)V",
        at = @At(
            value = "INVOKE",
            target = "Lcom/blib/api/client/animation/v1/animator/AzAnimator;setCustomAnimations(Ljava/lang/Object;F)V"
        )
    )
    private void avp_human$cryoPose(AzAnimator<?, ?> self, Object animatable, float partialTicks) {
        if (animatable instanceof Entity entity) {
            if (CryoDisplay.isDisplay(entity) && CryoPose.apply(self, entity)) {
                return;
            }

            if (com.human.client.render.cryo.CryoIcon.isIcon(entity) && CryoPose.applyIcon(self, entity)) {
                return;
            }

            // A mob frozen solid starts no new clips: its pose is held where it froze
            // (MixinAzModelRenderer_FrozenSolid).
            if (
                com.human.client.freeze.FrozenSolidClient.isFrozen(entity)
                    && !com.human.compatibility.avp_predator.HumanPredatorNet.isNettedOnClient(entity)
            ) {
                return;
            }
        }

        @SuppressWarnings("unchecked")
        var typed = (AzAnimator<Object, Object>) self;
        typed.setCustomAnimations(animatable, partialTicks);
    }
}
