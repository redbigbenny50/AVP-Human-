package com.human.client;

import com.human.client.fluid.FluidColors;
import com.human.client.render.entity.ColonistOutfits;
import com.human.client.render.entity.WeylandYutaniEmployeeOutfits;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/**
 * Forgets client caches built from resource packs (fluid window colours, colonist and W-Y outfit lists, machine fluid
 * overlays), so a pack change shows without a restart. Each rebuilds lazily on its next use.
 */
public final class HumanClientCacheReset implements ResourceManagerReloadListener {

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        FluidColors.clear();
        ColonistOutfits.forget();
        WeylandYutaniEmployeeOutfits.forget();
        com.human.client.screen.ElectricMachineScreen.forgetOverlays();
    }
}
