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
 * The human head item: vanilla's player head model with the head's own painted skin, drawn as vanilla's item renderer
 * draws a skull. Worn, vanilla places it as an ordinary item, so for HEAD this undoes that transform and applies a
 * skull's (both read from CustomHeadLayer), putting it exactly where a worn player head sits.
 * <p>
 * Extends AzItemRenderer only for BLib's renderer registration; the geo model is never loaded.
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
