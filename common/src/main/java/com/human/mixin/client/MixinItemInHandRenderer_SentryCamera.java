package com.human.mixin.client;

import com.human.client.camera.SentryCameraClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While the sentry camera is active, no first-person hands or held items are drawn: vanilla draws them in first-person
 * mode whatever entity the camera is on. Cut at {@code ItemInHandRenderer.renderHandsWithItems} so a pipeline that runs
 * the hand pass itself is covered too, if it draws through this method (not verified against Iris).
 */
@Mixin(ItemInHandRenderer.class)
public class MixinItemInHandRenderer_SentryCamera {

    @Inject(method = "renderHandsWithItems", at = @At("HEAD"), cancellable = true)
    private void avp_human$noHandsInSentryView(
        float partialTicks,
        PoseStack poseStack,
        MultiBufferSource.BufferSource bufferSource,
        LocalPlayer player,
        int packedLight,
        CallbackInfo callbackInfo
    ) {
        if (SentryCameraClient.isActive()) {
            callbackInfo.cancel();
        }
    }
}
