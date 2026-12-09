package com.human.neoforge.fluid;

import com.human.common.gameplay.machine.MachinePorts;

/**
 * NeoForge caches which capabilities a block exposes per side. When machine ports change, that block's cache is
 * dropped, or another mod's pipe would use the old sides until the chunk reloaded.
 */
public final class NeoForgePortRefresh {

    private NeoForgePortRefresh() {}

    public static void install() {
        MachinePorts.installCapabilityRefresh((level, pos) -> level.invalidateCapabilities(pos));
    }
}
