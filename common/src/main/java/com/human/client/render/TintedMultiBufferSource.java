package com.human.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;

/**
 * Hands out tinted vertex consumers in place of ordinary ones.
 * <p>
 * Swapped in at the dispatcher, so it works for any renderer, including AzEntityRenderer (which does not extend
 * LivingEntityRenderer). It is ordinary depth-tested geometry, not a framebuffer pass, so walls occlude it and shader
 * packs have no post chain to replace.
 */
public record TintedMultiBufferSource(
    MultiBufferSource delegate,
    int tintColor,
    float strength,
    int overlayPacked
) implements MultiBufferSource {

    /**
     * Leaves the fire alone: the dispatcher hands this same buffer source to {@code renderFlame} right after the
     * entity, and forcing the mark's overlay onto fire quads turns flames into flat slabs. Matched by render type,
     * since the dispatcher gives no other signal about which part is being drawn.
     */
    @Override
    public VertexConsumer getBuffer(RenderType renderType) {
        if (renderType == Sheets.cutoutBlockSheet()) {
            return delegate.getBuffer(renderType);
        }

        return new TintedVertexConsumer(delegate, renderType, tintColor, strength, overlayPacked);
    }
}
