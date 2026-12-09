package com.human.mixin.client;

import com.human.common.gameplay.entity.living.dog.MarineDog;
import com.human.common.gameplay.entity.living.human.AbstractHuman;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts a latched Gigeresque facehugger on the face of our humans and the marine dog. Gigeresque only places huggers for
 * host types in its own head table, so ours sat on top of the head. Uses Gigeresque's face math with avp_alien's head
 * numbers, copied so avp_alien isn't needed. {@code @Pseudo}, {@code require = 0}: no-op without Gigeresque.
 */
@Pseudo
@Mixin(targets = "mods.cybercat.gigeresque.client.entity.model.FacehuggerModelRenderer", remap = false)
public abstract class MixinGigFacehuggerModelRenderer_HumanFace {

    /** avp_alien's standard facehugger height; profiles are authored against it. */
    private static final double REFERENCE_HUGGER_HEIGHT = 0.25;

    /** Human head: pivot x/y/z, vertical offset, face offset - in blocks (pixels / 16). */
    private static final double[] HUMAN = { 0.0, 24.0 / 16.0, 0.0, -10.0 / 16.0, 4.0 / 16.0 };

    /** Vanilla wolf head (avp_alien wolf profile), used by the marine dog. */
    private static final double[] DOG = { 1.0 / 16.0, 10.5 / 16.0, -7.0 / 16.0, -9.1579 / 16.0, 11.6 / 16.0 };

    @Inject(method = "applyRotations", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void avp_human$placeOnFace(
        @Coerce Entity facehugger,
        PoseStack poseStack,
        float ageInTicks,
        float rotationYaw,
        float partialTick,
        float nativeScale,
        CallbackInfo ci
    ) {
        if (!facehugger.isPassenger() || !(facehugger.getVehicle() instanceof LivingEntity host)) {
            return;
        }

        double[] head;

        if (host instanceof AbstractHuman) {
            head = HUMAN;
        } else if (host instanceof MarineDog) {
            head = DOG;
        } else {
            return;
        }

        // Profiles scale with the host's real size (a baby or a scaled mob), as avp_alien's data profiles do.
        var scale = Mth.clamp((double) host.getScale(), 0.25, 4.0);
        var pivotX = head[0] * scale;
        var pivotY = head[1] * scale;
        var pivotZ = head[2] * scale;

        var bodyYaw = Mth.rotLerp(partialTick, host.yBodyRotO, host.yBodyRot);
        var headYaw = Mth.rotLerp(partialTick, host.yHeadRotO, host.yHeadRot) - bodyYaw;
        var headPitch = Mth.rotLerp(partialTick, host.getXRot(), host.xRotO);

        poseStack.mulPose(Axis.YN.rotationDegrees(bodyYaw));
        poseStack.translate(pivotX, pivotY - host.getBbHeight(), -pivotZ);
        poseStack.mulPose(Axis.YN.rotationDegrees(headYaw));
        poseStack.mulPose(Axis.XP.rotationDegrees(headPitch));
        poseStack.translate(-pivotX, -pivotY + host.getBbHeight(), pivotZ);
        poseStack.translate(
            0.0,
            head[3] * scale,
            head[4] * scale + facehugger.getBbHeight() - REFERENCE_HUGGER_HEIGHT
        );

        ci.cancel();
    }
}
