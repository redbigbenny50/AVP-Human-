package com.human.compatibility.ad_astra;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/**
 * Ad Astra's three environmental hazards from its public API ({@code OxygenApi.API.hasOxygen},
 * {@code TemperatureApi.API.isHot} / {@code isCold}), the same calls its own {@code entityTick} makes. Ad Astra is
 * compile-only: every Ad Astra type lives in {@link Compatibility}, which loads only after the mod check passes.
 */
public final class AdAstraHazards {

    /** True when there is no breathable air at this position (space, an unpressurised planet, outside a bubble). */
    public static boolean isAirless(Level level, BlockPos pos) {
        return AdAstra.MOD.isLoaded() && Compatibility.isAirless(level, pos);
    }

    public static boolean isExtremeHeat(Level level, BlockPos pos) {
        return AdAstra.MOD.isLoaded() && Compatibility.isExtremeHeat(level, pos);
    }

    public static boolean isExtremeCold(Level level, BlockPos pos) {
        return AdAstra.MOD.isLoaded() && Compatibility.isExtremeCold(level, pos);
    }

    private static final class Compatibility {

        private static boolean isAirless(Level level, BlockPos pos) {
            return !earth.terrarium.adastra.api.systems.OxygenApi.API.hasOxygen(level, pos);
        }

        private static boolean isExtremeHeat(Level level, BlockPos pos) {
            return earth.terrarium.adastra.api.systems.TemperatureApi.API.isHot(level, pos);
        }

        private static boolean isExtremeCold(Level level, BlockPos pos) {
            return earth.terrarium.adastra.api.systems.TemperatureApi.API.isCold(level, pos);
        }

        private Compatibility() {
            throw new UnsupportedOperationException();
        }
    }

    private AdAstraHazards() {
        throw new UnsupportedOperationException();
    }
}
