package com.human.client.render;

import com.human.mixin.client.BufferBuilderAccessor;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;

/**
 * A vertex consumer that blends every colour toward a highlight tint, keeping shading readable. Only
 * {@code setColor(int,int,int,int)} is overridden: every other colour method is a default that funnels into it, so
 * overriding them too would tint twice.
 */
public class TintedVertexConsumer implements VertexConsumer {

    /**
     * Not final: the buffer underneath can be closed mid-model. Vanilla's buffer source shares one builder between
     * non-fixed render types, and BLib models switch types per bone; BLib refreshes buffers it can see into, not this
     * wrapper. So each vertex re-fetches the same render type if the builder stopped building ("Not building!" crash
     * otherwise).
     */
    private VertexConsumer delegate;

    private final MultiBufferSource source;

    private final RenderType renderType;

    private final int tintRed;

    private final int tintGreen;

    private final int tintBlue;

    private final float strength;

    private final int overlayPacked;

    public TintedVertexConsumer(
        MultiBufferSource source,
        RenderType renderType,
        int tintColor,
        float strength,
        int overlayPacked
    ) {
        this.source = source;
        this.renderType = renderType;
        this.delegate = source.getBuffer(renderType);
        this.tintRed = (tintColor >> 16) & 0xFF;
        this.tintGreen = (tintColor >> 8) & 0xFF;
        this.tintBlue = tintColor & 0xFF;
        this.strength = Math.max(0.0F, Math.min(1.0F, strength));
        this.overlayPacked = overlayPacked;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        // Alpha passes through untouched; tinting it would make the target see-through.
        delegate.setColor(blend(red, tintRed), blend(green, tintGreen), blend(blue, tintBlue), alpha);
        return this;
    }

    private int blend(int original, int tint) {
        return Math.round(original * (1.0F - strength) + tint * strength);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        if (isClosed(delegate)) {
            delegate = source.getBuffer(renderType);
        }

        delegate.addVertex(x, y, z);
        return this;
    }

    /**
     * Whether the buffer underneath has had its batch ended, the same test as BLib's
     * {@code AzModelRenderer.isBufferInactive}. Only a bare builder is checked: the highlight never wraps vanilla's
     * outline, and glint-wrapped armour and items finish with their buffer before the batch can end.
     */
    private static boolean isClosed(VertexConsumer buffer) {
        return buffer instanceof BufferBuilder builder && !((BufferBuilderAccessor) builder).avp_human$isBuilding();
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        delegate.setUv(u, v);
        return this;
    }

    /**
     * Replaces the overlay with the caller's packed row. The overlay mixes over the colour after the tint
     * (rendertype_entity_cutout.fsh), so it can only paint over it: rows 0-7 paint red at a fixed alpha (the lock
     * mark), rows 8-15 wash toward white (a hit flash). This also hides the hurt flash on the locked target.
     */
    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(overlayPacked & 0xFFFF, overlayPacked >> 16 & 0xFFFF);
        return this;
    }

    /**
     * Forces full brightness. Vertex colour only multiplies, so on a near-black texture the tint is invisible until the
     * model is lit. FULL_BRIGHT is 0xF000F0 (block and sky light 15); larger values overrun the lightmap.
     */
    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(LightTexture.FULL_BRIGHT & 0xFFFF, LightTexture.FULL_BRIGHT >> 16 & 0xFFFF);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float normalX, float normalY, float normalZ) {
        delegate.setNormal(normalX, normalY, normalZ);
        return this;
    }
}
