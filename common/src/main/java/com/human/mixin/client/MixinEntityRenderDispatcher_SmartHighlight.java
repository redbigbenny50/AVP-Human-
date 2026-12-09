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
 * Swaps in a tinting buffer source for the smart tracker's locked target. Hooked at the dispatcher so BLib entities
 * (which extend {@code EntityRenderer} directly) are covered too. Client-side and viewer-specific: nothing is synced.
 * The gun is re-checked per frame so a stale target doesn't glow after the weapon is put away.
 */
@Mixin(EntityRenderDispatcher.class)
public class MixinEntityRenderDispatcher_SmartHighlight {

    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private MultiBufferSource avp_human$tintLockedTarget(MultiBufferSource bufferSource, Entity entity) {
        var profile = SmartHighlight.profileFor(entity);

        // Only a colour tint needs the wrapper: light and overlay are passed as ordinary values (the packed-light hook
        // below and the overlay mixins), so Sodium keeps its fast path. Strength 0 still marks the target, untinted.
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
     * The locked target is drawn at full brightness, which lifts a near-black xenomorph out of the dark. Body, armour
     * and held items all use the light the dispatcher hands the renderer.
     */
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private int avp_human$lightLockedTarget(int packedLight, Entity entity) {
        return SmartHighlight.profileFor(entity) == null ? packedLight : LightTexture.FULL_BRIGHT;
    }
}
