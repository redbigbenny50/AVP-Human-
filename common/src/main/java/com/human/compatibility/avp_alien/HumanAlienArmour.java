package com.human.compatibility.avp_alien;

import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Asks avp_alien how much of a bullet a xenomorph's armour turns aside, given the caliber and where it landed: the
 * caliber exists only here and the armour rule only there. Returns 1.0 when avp_alien is absent.
 * <p>
 * The guard is the inner class, not the if: the JVM resolves a method's referenced types on verification, so every
 * avp_alien reference lives in {@link Compatibility}, which loads only once control reaches it.
 */
public final class HumanAlienArmour {

    private HumanAlienArmour() {}

    /**
     * @param limbPath the path of the struck limb volume's id, or null for a plain body hit
     * @param caliber  the ammunition class - see {@code GunCalibers}
     * @return a multiplier for the damage; 1.0 when there is no rule
     */
    public static float damageMultiplier(LivingEntity target, @Nullable String limbPath, String caliber) {
        if (!AVPAlien.MOD.isLoaded()) {
            return 1.0F;
        }

        return Compatibility.damageMultiplier(target, limbPath, caliber);
    }

    /** Everything that names an avp_alien type lives here, so it loads only after the guard above passes. */
    private static final class Compatibility {

        private static float damageMultiplier(LivingEntity target, @Nullable String limbPath, String caliber) {
            return com.alien.common.gameplay.entity.dismemberment.BulletResistance.damageMultiplier(
                target,
                limbPath,
                caliber
            );
        }
    }
}
