package com.human.client.render.entity;

import com.blib.api.client.render.v1.AzLayerRenderer;
import com.blib.api.client.render.v1.entity.model.AzEntityModelRenderer;
import com.blib.api.client.render.v1.entity.pipeline.AzEntityRendererPipeline;
import com.human.common.gameplay.entity.living.human.AbstractHuman;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;

import java.util.UUID;

/**
 * The Az model renderer for humans, plus vanilla {@code PlayerRenderer}'s whole-body tilt while swimming, which BLib's
 * renderer lacks. A straight port of {@code setupRotations}'s swim branch, applied in the same entity frame, so no sign
 * conversion is needed. The matching limb stroke is in {@code MarineAnimator} because those are bone writes.
 */
public class HumanEntityModelRenderer<T extends AbstractHuman> extends AzEntityModelRenderer<T> {

    /** Vanilla: a swimmer lies flat, and in water follows its own pitch on top of that. */
    private static final float SWIM_TILT_DEGREES = -90.0F;

    /** Vanilla's offset so the flat body sits at water level rather than pivoting at the feet. */
    private static final float SWIM_OFFSET_Y = -1.0F;

    private static final float SWIM_OFFSET_Z = 0.3F;

    public HumanEntityModelRenderer(
        AzEntityRendererPipeline<T> entityRendererPipeline,
        AzLayerRenderer<UUID, T> layerRenderer
    ) {
        super(entityRendererPipeline, layerRenderer);
    }

    @Override
    protected void applyRotations(
        T animatable,
        PoseStack poseStack,
        float ageInTicks,
        float rotationYaw,
        float partialTick,
        float nativeScale
    ) {
        // A pit scramble stays upright, chest to the wall: no swim tilt or offset, and the yaw comes from the synced
        // wall direction because the interpolated body rotation can drift while the body is not moving.
        var scrambleDirection = animatable.scrambleDirection.get();

        if (scrambleDirection >= 0) {
            var wallYaw = net.minecraft.core.Direction.from2DDataValue(scrambleDirection).toYRot();
            super.applyRotations(animatable, poseStack, ageInTicks, wallYaw, partialTick, nativeScale);
            return;
        }

        super.applyRotations(animatable, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);

        var swimAmount = animatable.getSwimAmount(partialTick);

        if (swimAmount <= 0.0F) {
            return;
        }

        var tilt = animatable.isInWater() ? SWIM_TILT_DEGREES - animatable.getXRot() : SWIM_TILT_DEGREES;

        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(swimAmount, 0.0F, tilt)));

        if (animatable.isVisuallySwimming()) {
            poseStack.translate(0.0F, SWIM_OFFSET_Y, SWIM_OFFSET_Z);
        }
    }
}
