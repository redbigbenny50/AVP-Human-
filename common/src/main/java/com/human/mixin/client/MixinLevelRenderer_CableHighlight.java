package com.human.mixin.client;

import com.human.client.render.CableHighlightDisplay;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * [stated] Nov 13 - draws the wiring tool's cable highlight (CableHighlightDisplay) at the same point in the frame as
 * the resonator sphere and the quarry hologram: world space, after the level. Returns at once unless a wiring tool is
 * in hand.
 */
@Mixin(LevelRenderer.class)
public class MixinLevelRenderer_CableHighlight {

    @Inject(
        method = "renderLevel",
        at = @At(
            value = "INVOKE",
            target = "Lorg/joml/Matrix4fStack;popMatrix()Lorg/joml/Matrix4fStack;",
            shift = At.Shift.BEFORE
        )
    )
    private void avp_human$renderCableHighlight(
        DeltaTracker deltaTracker,
        boolean renderBlockOutline,
        Camera camera,
        GameRenderer gameRenderer,
        LightTexture lightTexture,
        Matrix4f projectionMatrix,
        Matrix4f positionMatrix,
        CallbackInfo callbackInfo
    ) {
        CableHighlightDisplay.render(camera.getPosition());
    }
}
