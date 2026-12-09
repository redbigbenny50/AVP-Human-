package com.human.mixin.client;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.human.client.targeting.SmartHighlight;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The smart tracker's mark on BLib models: sets the overlay BLib's pipeline uses for the whole render, at the end of
 * {@code populate}. Not on {@code getPackedOverlay}, whose bridge method would need a Minecraft descriptor this
 * {@code remap = false} mixin cannot remap. Vanilla-style mobs use {@code MixinLivingEntityRenderer_SmartHighlight}.
 */
@Mixin(value = AzRendererPipelineContext.class, remap = false)
public abstract class MixinAzRendererPipelineContext_SmartHighlight {

    @Inject(method = "populate", at = @At("TAIL"))
    private void avp_human$markLockedTarget(CallbackInfo ci) {
        var context = (AzRendererPipelineContext<?, ?>) (Object) this;

        if (context.animatable() instanceof LivingEntity living && SmartHighlight.profileFor(living) != null) {
            context.setPackedOverlay(SmartHighlight.overlayFor(living));
        }
    }
}
