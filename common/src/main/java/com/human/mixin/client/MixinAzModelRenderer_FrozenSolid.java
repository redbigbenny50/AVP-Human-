package com.human.mixin.client;

import com.blib.api.client.animation.v1.animator.AzAnimator;
import com.blib.api.client.render.v1.AzModelRenderer;
import com.blib.internal.client.render.util.RenderUtil;
import com.human.client.freeze.FrozenSolidClient;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A mob frozen solid holds its animation on the frame it froze in. It is still posed every frame (the model's bones are
 * shared between mobs) but without ticking its clock, whose "last ticked" time is kept at the present so thawing
 * doesn't jump ahead. {@code MixinAzAnimator_CryoPose} stops new clips from starting while frozen.
 */
@Mixin(value = AzModelRenderer.class, remap = false)
public abstract class MixinAzModelRenderer_FrozenSolid {

    @Inject(method = "handleAnimation", at = @At("HEAD"), cancellable = true)
    private void avp_human$holdFrozenPose(AzAnimator<?, ?> animator, Object animatable, float partialTick, CallbackInfo callback) {
        if (!(animatable instanceof Entity entity) || !FrozenSolidClient.isFrozen(entity)) {
            return;
        }

        // The net pose takes priority: a netted mob is posed by its own animator, frozen or not. Frost and net are
        // both still drawn over it.
        if (com.human.compatibility.avp_predator.HumanPredatorNet.isNettedOnClient(entity)) {
            return;
        }

        @SuppressWarnings("unchecked")
        var typed = (AzAnimator<Object, Object>) animator;

        typed.animate(animatable, partialTick, false);
        ((AzAnimationTimerAccessor) typed.context().timer()).avp_human$setLastGameTickTime(RenderUtil.getCurrentTick());
        callback.cancel();
    }
}
