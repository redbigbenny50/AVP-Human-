package com.human.client.render.hud;

import com.human.common.gameplay.item.gun.targeting.GunTargetingProfile;

/**
 * The frame's geometry, computed in one place so drawing and the acquisition test never disagree: the frame is the
 * acquisition rule, so a target visibly inside it must always be able to lock.
 */
public record SmartHudLayout(
    int left,
    int top,
    int right,
    int bottom,
    int centerX,
    int centerY
) {

    public static SmartHudLayout of(GunTargetingProfile profile, int guiWidth, int guiHeight) {
        var centerX = (guiWidth - 1) / 2;
        var centerY = (guiHeight - 1) / 2;

        // Clamped to leave room for the side panels and scales; a frame running off the edge reads as a bug.
        var frameWidth = Math.min(profile.frameWidth(), Math.max(80, guiWidth - 170));
        var frameHeight = Math.min(profile.frameHeight(), Math.max(60, guiHeight - 90));

        return new SmartHudLayout(
            centerX - frameWidth / 2,
            centerY - frameHeight / 2,
            centerX + frameWidth / 2,
            centerY + frameHeight / 2,
            centerX,
            centerY
        );
    }

    public boolean contains(float x, float y) {
        return x >= left && x <= right && y >= top && y <= bottom;
    }

    /** Distance from the reticle, in pixels - the score used to pick the most central contact. */
    public double distanceFromCenter(float x, float y) {
        var deltaX = x - centerX;
        var deltaY = y - centerY;

        return Math.sqrt(deltaX * deltaX + deltaY * deltaY);
    }
}
