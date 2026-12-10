package com.human.client.render.cryo;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.human.HumanResources;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.function.Function;

/**
 * The frost overlay on BLib-rendered specimens (every xenomorph), built like avp_predator's {@code AzNetOverlay}: the
 * posed geometry is re-drawn with this texture through {@code reRender}, skipping zero-thickness cubes, with the armour
 * render type so it sits on the surface without z-fighting.
 */
public final class AzFrostOverlay {

    public static final ResourceLocation TEXTURE = HumanResources.location("textures/entity/cryo_frost.png");

    /**
     * Translucent so the specimen's details show through. The frost art carries its own soft transparency; this colour
     * only takes it down to 70% overall.
     */
    public static final int FROST_COLOUR = 0xB3FFFFFF;

    /**
     * True while the frost pass is drawing (render thread only). BLib draws bones with a texture override in every
     * pass, so {@code MixinAzModelRenderer_FrostPass} reads this to send every bone to the frost buffer (else the queen
     * shows no frost).
     */
    private static boolean frostPass;

    private AzFrostOverlay() {}

    public static boolean inFrostPass() {
        return frostPass;
    }

    public static <K, T> void render(AzRendererPipelineContext<K, T> context) {
        var target = context.animatable() instanceof Entity entity ? entity : context.currentEntity();

        // A cryotank specimen, or a live mob frozen solid (FrozenSolid).
        if (target == null || !CryoDisplay.isDisplay(target) && !com.human.client.freeze.FrozenSolidClient.isFrozen(target)) {
            return;
        }

        var pipeline = context.rendererPipeline();
        var baseTexture = pipeline.config().textureLocation(context.currentEntity(), context.animatable());
        var scale = FrostTextureScale.forEntity(baseTexture, Function.identity());
        var type = RenderType.entityTranslucent(TEXTURE);

        var previousType = context.renderType();
        var previousConsumer = context.vertexConsumer();
        var previousSkipFlatCubes = context.skipFlatCubes();
        var previousColour = context.renderColor();

        context.setRenderType(type);
        context.setRenderColor(FROST_COLOUR);
        // One density on every mob: coordinates scaled on the way in (see ScaledUvVertexConsumer).
        context.setVertexConsumer(
            com.blib.api.client.render.v1.ScaledUvVertexConsumer.of(context.multiBufferSource().getBuffer(type), scale)
        );
        context.setSkipFlatCubes(true);
        frostPass = true;

        try {
            pipeline.reRender(context);
        } finally {
            frostPass = false;
        }

        context.setRenderColor(previousColour);
        context.setSkipFlatCubes(previousSkipFlatCubes);
        context.setRenderType(previousType);
        context.setVertexConsumer(previousConsumer);
    }
}
