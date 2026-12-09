package com.human.compatibility.avp_alien;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * The resonator's one call into avp_alien, in its own class so nothing of avp_alien loads unless it is installed
 * (callers check AVPAlien.MOD.isLoaded() first).
 * <p>
 * An older avp_alien has no Resonance class; that failure is caught and logged once and the field stays off, instead of
 * throwing from a block entity tick.
 */
public final class AlienResonanceBridge {

    private static volatile boolean unavailable;

    private AlienResonanceBridge() {}

    public static void pulse(ServerLevel level, BlockPos resonator) {
        if (unavailable) {
            return;
        }

        try {
            com.alien.common.gameplay.resonance.Resonance.pulse(level, resonator);
        } catch (LinkageError error) {
            unavailable = true;
            com.human.Human.LOGGER.error(
                "Resonator: this avp_alien has no resonance field (it is older than this avp_human). Update avp_alien - the resonator stays off until then.",
                error
            );
        }
    }
}
