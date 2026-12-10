package com.human.client.render.cryo;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

/**
 * The frost overlay on vanilla-model mobs frozen in a cryotank or frozen solid. Like avp_predator's
 * {@code NetOverlayLayer}: it redraws the mob's own posed model with the frost texture, so the frost follows the
 * silhouette. Added to every living-entity renderer, so it returns at once for everything else.
 */
public class FrostOverlayLayer<T extends Entity, M extends EntityModel<T>> extends RenderLayer<T, M> {

    private static final ResourceLocation TEXTURE = AzFrostOverlay.TEXTURE;

    public FrostOverlayLayer(RenderLayerParent<T, M> parent) {
        super(parent);
    }

    @Override
    public void render(
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        @NotNull T entity,
        float limbSwing,
        float limbSwingAmount,
        float partialTick,
        float ageInTicks,
        float netHeadYaw,
        float headPitch
    ) {
        // This layer is on every living renderer, so leave immediately unless the mob is a cryotank specimen or a
        // live mob frozen solid (FrozenSolid).
        if (!CryoDisplay.isDisplay(entity) && !com.human.client.freeze.FrozenSolidClient.isFrozen(entity)) {
            return;
        }

        var scale = FrostTextureScale.forEntity(entity, this::textureFor);
        // Translucent and see-through, as on the Az path - see AzFrostOverlay.FROST_COLOUR.
        var type = RenderType.entityTranslucent(TEXTURE);

        poseStack.pushPose();

        // No inflate: drawn coplanar with the already-posed parent model. Villagers hide their hat parts per their hat
        // metadata (drawn even when the texture is empty); other mobs, like witches, hide an inherited hat_rim.
        var hidden = entity instanceof net.minecraft.world.entity.npc.VillagerDataHolder
            ? VillagerHatMeta.hasHat(entity) ? java.util.List.<ModelPart>of() : hideHatParts(getParentModel(), true)
            : hideHatParts(getParentModel(), false);

        getParentModel().renderToBuffer(
            poseStack,
            // The frost keeps one density on every mob: its coordinates are scaled on the way into the buffer (the
            // texture matrix this used was ignored by the entity shader, and its batch flush cost a draw per mob).
            com.blib.api.client.render.v1.ScaledUvVertexConsumer.of(buffers.getBuffer(type), scale),
            packedLight,
            OverlayTexture.NO_OVERLAY,
            AzFrostOverlay.FROST_COLOUR
        );
        restoreHatParts(hidden);

        poseStack.popPose();
    }

    /** {@code getTextureLocation} is protected on the layer, so it is reached through a method reference. */
    private ResourceLocation textureFor(T entity) {
        return getTextureLocation(entity);
    }

    /**
     * Sets {@code hat_rim} - and, when {@code hatToo}, {@code hat} - (under {@code head}) invisible, and returns the
     * parts that were visible. A model without those parts is left alone.
     */
    private static java.util.List<ModelPart> hideHatParts(EntityModel<?> model, boolean hatToo) {
        if (!(model instanceof HierarchicalModel<?> hierarchical) || !hierarchical.root().hasChild("head")) {
            return java.util.List.of();
        }

        var head = hierarchical.root().getChild("head");
        var hidden = new java.util.ArrayList<ModelPart>(2);

        if (head.hasChild("hat")) {
            var hat = head.getChild("hat");

            if (hatToo) {
                hideIfVisible(hat, hidden);
            }

            if (hat.hasChild("hat_rim")) {
                hideIfVisible(hat.getChild("hat_rim"), hidden);
            }
        }

        return hidden;
    }

    private static void hideIfVisible(ModelPart part, java.util.List<ModelPart> hidden) {
        if (part.visible) {
            part.visible = false;
            hidden.add(part);
        }
    }

    private static void restoreHatParts(java.util.List<ModelPart> hidden) {
        for (var part : hidden) {
            part.visible = true;
        }
    }
}
