package com.human.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.human.HumanResources;
import com.human.client.render.block.HumanHeadTextures;
import com.human.common.gameplay.head.HumanHeadLook;
import com.human.common.registry.init.HumanDataComponents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.SkullModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - the human head item: vanilla's player head model with the head's own painted skin.
 * <p>
 * The item model is vanilla's template_skull, so in the hand, the slot, on the ground and in a frame it is placed just
 * like a player head, and this draws it as vanilla's item renderer draws a skull (renderSkull at 180 degrees).
 * </p>
 * <p>
 * Worn, vanilla treats it as an ordinary item, not a skull: CustomHeadLayer moves to the head ({@code translateToHead}:
 * down 0.25, turned 180, scaled 0.625 / -0.625 / -0.625) and the item renderer then shifts by -0.5. A real skull
 * instead gets scale 1.1875 / -1.1875 / -1.1875 and -0.5 / 0 / -0.5 (read in CustomHeadLayer's source). So for HEAD
 * this undoes the first and applies the second, and the head sits exactly where a worn player head does.
 * </p>
 * <p>
 * Extends AzItemRenderer only to use BLib's item renderer registration on both loaders; it never draws through the geo
 * pipeline, so the config's model is never loaded.
 * </p>
 */
public class HumanHeadItemRenderer extends AzItemRenderer {

    private SkullModel model;

    public HumanHeadItemRenderer() {
        super(
            AzItemRendererConfig.builder(
                HumanResources.location("geo/item/armor_case.geo.json"),
                HumanResources.location("textures/item/armor_case.png")
            ).build()
        );
    }

    @Override
    public void renderByGui(
        ItemStack stack,
        ItemDisplayContext transformType,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight
    ) {
        draw(stack, transformType, poseStack, source, packedLight);
    }

    @Override
    public void renderByItem(
        ItemStack stack,
        ItemDisplayContext transformType,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource source,
        int packedLight
    ) {
        draw(stack, transformType, poseStack, source, packedLight);
    }

    private void draw(
        ItemStack stack,
        ItemDisplayContext transformType,
        PoseStack poseStack,
        MultiBufferSource source,
        int packedLight
    ) {
        var look = stack.getOrDefault(HumanDataComponents.HUMAN_HEAD_LOOK.get(), HumanHeadLook.DEFAULT);
        poseStack.pushPose();

        if (transformType == ItemDisplayContext.HEAD) {
            // Undo translateToHead and the item renderer's -0.5 shift (in reverse order)...
            poseStack.translate(0.5F, 0.5F, 0.5F);
            poseStack.scale(1.0F / 0.625F, -1.0F / 0.625F, -1.0F / 0.625F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-180.0F));
            poseStack.translate(0.0F, 0.25F, 0.0F);
            // ...then place it as CustomHeadLayer places a skull.
            poseStack.scale(1.1875F, -1.1875F, -1.1875F);
            poseStack.translate(-0.5F, 0.0F, -0.5F);
        }

        SkullBlockRenderer.renderSkull(null, 180.0F, 0.0F, poseStack, source, packedLight, model(), HumanHeadTextures.renderType(look));
        poseStack.popPose();
    }

    private SkullModel model() {
        if (model == null) {
            model = new SkullModel(Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.PLAYER_HEAD));
        }

        return model;
    }
}
