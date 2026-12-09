package com.human.common.gameplay.item.gun.pipeline.step.impl;

import com.human.common.gameplay.item.gun.GunReloading;
import com.human.common.gameplay.item.gun.pipeline.GunShootContext;
import com.human.common.gameplay.item.gun.pipeline.GunShootResult;
import com.human.common.gameplay.item.gun.pipeline.step.GunShootStep;
import net.minecraft.world.entity.player.Player;

/**
 * Decides whether the gun has a round to fire, and starts a reload when it does not.
 * <p>
 * Don't add an Old Painless special case: it is an ordinary magazine-fed gun now. The drum is consumed by
 * {@code GunReloading.reload}, rounds by {@code GunShootContext.consumeAmmunition}, and an empty magazine auto-reloads
 * like any other weapon. An old branch that ate drums from the inventory per shot left it firing only in creative.
 */
public class CheckReloadingStep implements GunShootStep {

    public static final CheckReloadingStep INSTANCE = new CheckReloadingStep();

    private CheckReloadingStep() {}

    @Override
    public GunShootResult apply(GunShootContext context) {
        var currentAmmunition = context.currentAmmunition();
        var isShooterImmortal = context.isShooterImmortal();
        var shooter = context.shooter();
        var level = shooter.level();

        if (
            // If shooter is not a player...
            !(shooter instanceof Player player)
                // OR player is immortal...
                || isShooterImmortal
        ) {
            // Then don't bother checking for reload requirements, just continue. Marines come through here too: their
            // ammunition is spent from the AMMUNITION component and GunStrategy owns their reload.
            return GunShootResult.CONTINUE;
        }

        if (currentAmmunition <= 0) {
            // NO-OP client-side, this step should run on both sides if set up correctly.

            if (!level.isClientSide) {
                // Already server-side, so perform the reload immediately.
                GunReloading.reload(player);
            }

            return GunShootResult.RELOADING;
        }

        return GunShootResult.CONTINUE;
    }
}
