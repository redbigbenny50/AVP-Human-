package com.human.client.render.layer.human;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzBlockAndItemLayer;
import com.human.common.gameplay.entity.living.human.AbstractHuman;
import com.mojang.math.Axis;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public class HumanItemLayer<T extends AbstractHuman> extends AzBlockAndItemLayer<UUID, T> {

    private static final String LEFT_HAND = "leftHand_Item";

    private static final String RIGHT_HAND = "rightHand_Item";

    @Override
    public ItemStack itemStackForBone(AzBone bone, T animatable) {
        return switch (bone.getName()) {
            case RIGHT_HAND -> animatable.getItemBySlot(EquipmentSlot.MAINHAND);
            case LEFT_HAND -> animatable.getItemBySlot(EquipmentSlot.OFFHAND);
            default -> null;
        };
    }

    @Override
    protected ItemDisplayContext getTransformTypeForStack(AzBone bone, ItemStack stack, T animatable) {
        // Nov 8 - the off hand is the LEFT hand: it used the right hand's context too, so off-hand items (the
        // dual-wield
        // dagger, shields) were drawn with right-hand angles on the left arm.
        return LEFT_HAND.equals(bone.getName()) ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
    }

    @Override
    protected void renderItemForBone(AzRendererPipelineContext<UUID, T> context, AzBone bone, ItemStack itemStack, T animatable) {
        context.poseStack().mulPose(Axis.XP.rotationDegrees(270));
        context.poseStack().mulPose(Axis.YP.rotationDegrees(0));
        context.poseStack().mulPose(Axis.ZP.rotationDegrees(0f));
        context.poseStack().translate(0.0D, 0.1D, -0.1D);
        // Nov 8 - drawn here instead of through super: BLib's AzBlockAndItemLayer always passes leftHand=false, and
        // vanilla mirrors a left-hand item only through that flag. Every avp_human item keeps identical left/right
        // display values and relies on it (1025 of them; none is hand-mirrored to compensate).
        var displayContext = getTransformTypeForStack(bone, itemStack, animatable);
        net.minecraft.client.Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(
                animatable,
                itemStack,
                displayContext,
                displayContext == ItemDisplayContext.THIRD_PERSON_LEFT_HAND,
                context.poseStack(),
                context.multiBufferSource(),
                animatable.level(),
                context.packedLight(),
                context.packedOverlay(),
                animatable.getId()
            );
    }
}
