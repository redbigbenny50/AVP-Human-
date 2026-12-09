package com.human.mixin.client;

import com.human.client.render.cryo.CryoIcon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Cryo specimen portraits for mobs drawn by GeckoLib: the flat green icon, as vanilla-style and BLib renderers already
 * get. GeckoLib's {@code defaultRender} gets the texture, calls {@code getRenderType}, draws, then {@code
 * applyRenderLayers}; an icon swaps in the green twin texture and skips the layers.
 * <p>
 * {@code @Pseudo} and {@code require = 0} make GeckoLib optional and a renamed method harmless; methods are targeted by
 * name with {@code @Coerce Object}, so nothing needs GeckoLib to compile. Per-bone layers (held items) are left alone.
 */
@Pseudo
@Mixin(targets = "software.bernie.geckolib.renderer.GeoEntityRenderer", remap = false)
public abstract class MixinGeoEntityRenderer_CryoIcon {

    /** The model's render type: an icon draws the flat green twin of its texture, cut out, like every other icon. */
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true, require = 0)
    private void avp_human$iconRenderType(
        @Coerce Object animatable,
        ResourceLocation texture,
        MultiBufferSource bufferSource,
        float partialTick,
        CallbackInfoReturnable<RenderType> callback
    ) {
        if (animatable instanceof Entity entity && CryoIcon.isIcon(entity)) {
            callback.setReturnValue(RenderType.entityCutoutNoCull(CryoIcon.flatFor(texture)));
        }
    }

    /** No render layers on an icon - a clean silhouette, as for vanilla and BLib mobs. */
    @Inject(method = "applyRenderLayers", at = @At("HEAD"), cancellable = true, require = 0)
    private void avp_human$noLayersOnIcons(
        PoseStack poseStack,
        @Coerce Object animatable,
        @Coerce Object model,
        RenderType renderType,
        MultiBufferSource bufferSource,
        VertexConsumer buffer,
        float partialTick,
        int packedLight,
        int packedOverlay,
        CallbackInfo callback
    ) {
        if (animatable instanceof Entity entity && CryoIcon.isIcon(entity)) {
            callback.cancel();
        }
    }
}
