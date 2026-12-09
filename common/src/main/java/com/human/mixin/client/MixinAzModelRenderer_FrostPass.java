package com.human.mixin.client;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzModelRenderer;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.human.client.render.cryo.AzFrostOverlay;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * During the frost pass every bone is drawn with the frost, whatever texture the model gives that bone. A bone with its
 * own texture override is drawn in that texture in every pass, so while {@link AzFrostOverlay#inFrostPass()} is set
 * {@code getOrRefreshRenderBuffer} returns the frost buffer instead, with no override (and no UV remapping).
 */
@Mixin(value = AzModelRenderer.class, remap = false)
public abstract class MixinAzModelRenderer_FrostPass<K, T> {

    @Inject(method = "getOrRefreshRenderBuffer", at = @At("HEAD"), cancellable = true)
    private void avp_human$frostEveryBone(
        boolean isReRender,
        AzRendererPipelineContext<K, T> context,
        AzBone bone,
        CallbackInfoReturnable<VertexConsumer> cir
    ) {
        if (AzFrostOverlay.inFrostPass()) {
            context.setTextureOverride(null);
            cir.setReturnValue(context.vertexConsumer());
        }
    }
}
