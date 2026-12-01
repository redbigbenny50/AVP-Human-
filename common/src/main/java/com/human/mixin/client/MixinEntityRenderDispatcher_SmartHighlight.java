package com.human.mixin.client;

import com.human.client.render.TintedMultiBufferSource;
import com.human.client.targeting.SmartHighlight;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Swaps in a tinting buffer source for the smart tracker's locked target.
 * <p>
 * ⚠⚠ AT THE DISPATCHER, NOT AT A RENDERER. Every entity renderer receives its buffer source from here, so one hook
 * covers vanilla mobs and BLib's azurelib entities alike. Hooking {@code LivingEntityRenderer} instead would have
 * missed every xenomorph, because {@code AzEntityRenderer} extends {@code EntityRenderer} directly.
 * </p>
 * <p>
 * ⚠ CLIENT-SIDE AND VIEWER-SPECIFIC. Nothing is written to the entity and nothing is synced - this colours one creature
 * in one player's eyes, the same principle avp_alien's xeno vision uses. Another player in the same room sees an
 * ordinary xenomorph.
 * </p>
 * <p>
 * ⚠ THE GUN IS RE-CHECKED HERE, NOT ASSUMED FROM THE TARGET. A stale target could otherwise keep glowing for a frame
 * after the weapon is put away, since the targeting scan runs on the game tick and this runs per frame.
 * </p>
 */
@Mixin(EntityRenderDispatcher.class)
public class MixinEntityRenderDispatcher_SmartHighlight {

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private MultiBufferSource avp_human$tintLockedTarget(MultiBufferSource bufferSource, Entity entity) {
        var profile = SmartHighlight.profileFor(entity);

        // Nov 30 - ⭐ ONLY A COLOUR TINT NEEDS THE WRAPPER NOW. The light and the overlay row - all the mark is when
        // strength is 0, as on the smartgun - are handed over as ordinary values (the packed-light hook below and the
        // two overlay mixins), so the target draws straight into the game's buffers and Sodium keeps its fast path.
        // ⚠ DO NOT GATE THE MARK ITSELF ON highlightStrength: strength 0 still marks the target, it just tints nothing.
        if (profile == null || profile.highlightStrength() <= 0.0F) {
            return bufferSource;
        }

        return new TintedMultiBufferSource(
            bufferSource,
            profile.highlightColor(),
            profile.highlightStrength(),
            SmartHighlight.overlayFor((LivingEntity) entity)
        );
    }

    /**
     * Nov 30 - the locked target is drawn at full brightness, which is what lifts a near-black xenomorph out of the
     * dark. Every part of it - body, armour, held items - is drawn with the light the dispatcher hands the renderer.
     */
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private int avp_human$lightLockedTarget(int packedLight, Entity entity) {
        return SmartHighlight.profileFor(entity) == null ? packedLight : LightTexture.FULL_BRIGHT;
    }
}
