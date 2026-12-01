package com.human.client.targeting;

import com.blib.api.client.posteffect.v1.BLibPostEffectFramework;
import com.human.common.gameplay.item.gun.targeting.GunTargetingProfile;
import com.human.common.gameplay.item.gun.targeting.SmartTargeting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Nov 30 - who the smart tracker marks this frame, and how. One place for the checks the render hooks share: the
 * dispatcher's light and buffer hooks and the two overlay hooks (vanilla's and BLib's).
 * <p>
 * ⭐ WHY THE MARK NO LONGER NEEDS A VERTEX WRAPPER. The mark is full brightness plus the overlay row, and both can be
 * handed to the renderer as ordinary values: the light as the dispatcher's packed light, the overlay through the two
 * functions every renderer asks for it. Drawing then goes straight into the game's own buffers, which Sodium writes on
 * its fast path. The wrapper ({@code TintedMultiBufferSource}) is now used only when a profile asks for a colour tint
 * (strength above 0), which no gun does today; Sodium logged it as a slower path.
 */
public final class SmartHighlight {

    /**
     * ⭐ THE MARK IS 50% WHITE FROM THE OVERLAY'S NON-HURT ROW.
     * <p>
     * The overlay's white rows fade with u - {@code (1 - u/15 * 0.75)} - so coverage runs 0% at u=0 to 75% at u=15. u=4
     * is 20%, walked down in play from 75 -> 60 -> 45 -> 35 -> 20. Just enough to lift a near-black xenomorph off the
     * ground; its own colour and shape carry the rest, and the brackets and lock circle do the marking.
     * <p>
     * ⚠ EACH STEP OF THE FIRST NUMBER IS 5% WHITE, and the ramp tops out at u=15 (75%). There is no finer control than
     * 5% - the overlay is a 16-pixel-wide texture, so u is an index into it, not a continuous value.
     * </p>
     * </p>
     * <p>
     * ⚠⚠ THE OUTLINE USED TO SWALLOW THIS. When an entity glows, LevelRenderer swaps the buffer source for an
     * OutlineBufferSource (line 1027), whose EntityOutlineGenerator OVERRIDES setUv1 and setUv2 to do NOTHING - overlay
     * and lightmap are discarded by design, because an outline is a flat silhouette. Wrapping that source meant the
     * mark was being written into a consumer that throws it away. With the outline gone, the buffer is the ordinary one
     * again and the overlay lands.
     * </p>
     * <p>
     * ⚠ THE BODY IS DELIBERATELY NEUTRAL NOW. The colour comes from the OUTLINE, which owes nothing to the texture and
     * can therefore be any hue at all - so the body does not need to carry the colour and should not fight it. A red
     * body against a green outline read as two unrelated effects.
     * </p>
     */
    public static final int MARK_OVERLAY = OverlayTexture.pack(4, OverlayTexture.v(false));

    /**
     * ⭐ HIT FEEDBACK IS THE VANILLA RED FLASH AGAIN. Marking with white frees the red rows, so a hit shows exactly what
     * a hit has always shown - which is one less thing for a player to learn.
     */
    public static final int HURT_OVERLAY = OverlayTexture.pack(0, OverlayTexture.RED_OVERLAY_V);

    private SmartHighlight() {}

    /**
     * The locked target's profile, when {@code entity} is the target being marked this frame; null otherwise. Never
     * during the predator vision's classification pass, which must see the world as it is.
     */
    public static @Nullable GunTargetingProfile profileFor(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity) || entity != SmartTargetingClient.target() || !SmartTargetingClient.isLocked()) {
            return null;
        }

        if (BLibPostEffectFramework.isClassificationPassActive()) {
            return null;
        }

        var player = Minecraft.getInstance().player;
        return player == null ? null : SmartTargeting.resolve(player.getMainHandItem());
    }

    /** The overlay a marked target is drawn with: red normally, white for the moment after a hit. */
    public static int overlayFor(LivingEntity target) {
        return target.hurtTime > 0 ? HURT_OVERLAY : MARK_OVERLAY;
    }
}
