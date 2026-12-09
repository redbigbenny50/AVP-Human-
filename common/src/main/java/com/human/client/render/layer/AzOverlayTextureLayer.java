package com.human.client.render.layer;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzRenderLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * Re-renders the whole model with a second texture laid over the first. A layer cannot swap the baked model, so the
 * overlay must use the model's own UV space (transparent except where it paints). Animated textures still work: the
 * mcmeta drives the frame.
 */
public class AzOverlayTextureLayer<K, T> implements AzRenderLayer<K, T> {

    private final Function<T, ResourceLocation> textureProvider;

    private final boolean emissive;

    public AzOverlayTextureLayer(Function<T, ResourceLocation> textureProvider, boolean emissive) {
        this.textureProvider = textureProvider;
        this.emissive = emissive;
    }

    @Override
    public void preRender(AzRendererPipelineContext<K, T> context) {}

    @Override
    public void renderForBone(AzRendererPipelineContext<K, T> context, AzBone bone) {}

    @Override
    public void render(AzRendererPipelineContext<K, T> context) {
        var texture = textureProvider.apply(context.animatable());

        if (texture == null) {
            return;
        }

        // entityCutout: alpha-tested, so transparent pixels write no depth (translucent left a hollow shell), and
        // culled
        // like the base pass (NoCull drew the interior over the exterior).
        var renderType = emissive ? RenderType.eyes(texture) : RenderType.entityCutout(texture);

        context.setRenderType(renderType);
        context.setVertexConsumer(context.multiBufferSource().getBuffer(renderType));

        if (emissive) {
            context.setPackedLight(net.minecraft.client.renderer.LightTexture.FULL_SKY);
        }

        context.setPackedOverlay(OverlayTexture.NO_OVERLAY);
        context.rendererPipeline().reRender(context);
    }
}
