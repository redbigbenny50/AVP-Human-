package com.human.common.gameplay.combat;

/**
 * A player that tracks a second attack-strength cooldown for its off hand. Vanilla has one
 * {@code attackStrengthTicker}, so alternating hands would just mean two weak hits; with a ticker per hand each blade
 * recovers on its own clock, which is what makes alternating faster.
 */
public interface OffHandAttacker {

    /** Whether the off hand has recovered enough for a full-strength strike. */
    boolean avp_human$isOffHandAttackReady();

    /** How far the off hand's cooldown has refilled, 0.0 to 1.0, mirroring {@code Player.getAttackStrengthScale}. */
    float avp_human$getOffHandAttackStrengthScale();

    void avp_human$resetOffHandAttackStrength();

    void avp_human$tickOffHandAttackStrength();
}
