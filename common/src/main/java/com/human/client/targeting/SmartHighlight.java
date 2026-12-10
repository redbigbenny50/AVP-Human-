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
 * Who the smart tracker marks this frame, and how; shared by the dispatcher's light and buffer hooks and the two
 * overlay hooks (vanilla's and BLib's). The mark is plain light and overlay values, so it draws into the game's own
 * buffers on Sodium's fast path. {@code TintedMultiBufferSource} is only used when a profile asks for a colour tint.
 */
public final class SmartHighlight {

    /**
     * The mark: overlay u=4 on the non-hurt row, about 20% white (u steps are 5% each, up to 75% at u=15). Enough to
     * lift a dark xenomorph off the ground; the outline carries the colour, so the body stays neutral.
     */
    public static final int MARK_OVERLAY = OverlayTexture.pack(4, OverlayTexture.v(false));

    /** Hit feedback is the vanilla red flash; marking with white leaves the red rows free. */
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

    /**
     * The overlay a marked target is drawn with: a light white normally, the vanilla red flash for the moment after a
     * hit.
     */
    public static int overlayFor(LivingEntity target) {
        return target.hurtTime > 0 ? HURT_OVERLAY : MARK_OVERLAY;
    }
}
