package com.human.mixin.client;

import com.human.client.targeting.SmartHighlight;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Nov 30 - the smart tracker's mark on vanilla-style mobs: the overlay row every {@link LivingEntityRenderer} asks for
 * when it draws the body. BLib's models get the same from {@code MixinAzRendererPipelineContext_SmartHighlight}.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class MixinLivingEntityRenderer_SmartHighlight {

    @Inject(method = "getOverlayCoords", at = @At("HEAD"), cancellable = true)
    private static void avp_human$markLockedTarget(LivingEntity entity, float u, CallbackInfoReturnable<Integer> cir) {
        if (SmartHighlight.profileFor(entity) != null) {
            cir.setReturnValue(SmartHighlight.overlayFor(entity));
        }
    }
}
