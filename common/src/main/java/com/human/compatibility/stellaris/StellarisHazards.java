package com.human.compatibility.stellaris;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Stellaris' no-air hazard, the one marines dress for, from its public {@code PlanetUtil.hasOxygenAt} (what its own
 * breathing check uses, room bubbles included). Same inner-class guard as {@code AdAstraHazards}; compile-only.
 */
public final class StellarisHazards {

    public static boolean isAirless(ServerLevel level, BlockPos pos) {
        return Stellaris.MOD.isLoaded() && Compatibility.isAirless(level, pos);
    }

    private static final class Compatibility {

        private static boolean isAirless(ServerLevel level, BlockPos pos) {
            return !com.st0x0ef.stellaris.common.utils.PlanetUtil.hasOxygenAt(level, pos);
        }

        private Compatibility() {
            throw new UnsupportedOperationException();
        }
    }

    private StellarisHazards() {
        throw new UnsupportedOperationException();
    }
}
