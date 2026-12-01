package com.human.mixin.client;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.human.client.targeting.SmartHighlight;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Nov 30 - the smart tracker's mark on BLib models (xenomorphs, yautja, marines): the overlay row BLib's pipeline uses
 * for the whole render, set right after BLib works it out. Vanilla-style mobs get the same from
 * {@code MixinLivingEntityRenderer_SmartHighlight}.
 * <p>
 * ⚠ AT THE END OF {@code populate}, NOT ON {@code getPackedOverlay}. The entity pipeline's {@code getPackedOverlay} has
 * a generated bridge method of the same name, so hooking it needs a written-out descriptor naming a Minecraft class -
 * which this mixin, being {@code remap = false} like every mixin into BLib, could not have remapped for Fabric.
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
