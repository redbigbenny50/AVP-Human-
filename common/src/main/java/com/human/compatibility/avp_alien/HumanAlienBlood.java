package com.human.compatibility.avp_alien;

import net.minecraft.world.entity.Entity;

import java.util.OptionalInt;

/**
 * Resolves the kill-effect fluid type for xenomorph strains without needing avp_alien at runtime. Every avp_alien
 * reference lives in the inner {@code Compatibility} class, which only loads after the mod check passes; an
 * {@code isLoaded()} check in the same method would not help, since the JVM resolves a method's types when verifying
 * it. Returns EMPTY so the caller keeps its own registry-key fallback.
 */
public final class HumanAlienBlood {

    /** Irradiated strain blood. */
    public static final int FLUID_IRRADIATED = 4;

    /** Nether-afflicted strain blood. */
    public static final int FLUID_NETHER = 3;

    /** Ordinary xenomorph acid. */
    public static final int FLUID_ACID = 1;

    public static OptionalInt fluidType(Entity entity) {
        if (!AVPAlien.MOD.isLoaded()) {
            return OptionalInt.empty();
        }

        return Compatibility.fluidType(entity);
    }

    /** Everything that names an avp_alien type lives here, so it loads only after the guard above passes. */
    private static final class Compatibility {

        private static OptionalInt fluidType(Entity entity) {
            if (!(entity instanceof com.alien.common.gameplay.entity.living.alien.Alien alien)) {
                return OptionalInt.empty();
            }

            if (alien.isIrradiated()) {
                return OptionalInt.of(FLUID_IRRADIATED);
            }

            if (alien.isNetherAfflicted()) {
                return OptionalInt.of(FLUID_NETHER);
            }

            return OptionalInt.of(FLUID_ACID);
        }

        private Compatibility() {
            throw new UnsupportedOperationException();
        }
    }

    private HumanAlienBlood() {
        throw new UnsupportedOperationException();
    }
}
