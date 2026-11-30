package com.human.neoforge.client;

import com.human.Human;
import com.human.client.HumanClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = Human.MOD_ID, dist = Dist.CLIENT)
public class HumanNeoForgeClient {

    public HumanNeoForgeClient(net.neoforged.bus.api.IEventBus modBus, net.neoforged.fml.ModContainer container) {
        HumanClient.initialize();
        // Nov 30 - [stated] "have configurator and other config mods bring up this screen": the mod list's Config
        // button (and Configured, which reads the same hook) opens the settings screen on this module's page.
        container.registerExtensionPoint(
            net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
            (ignoredContainer, parent) -> com.blib.api.client.settings.v1.SettingsScreen.forConfigButton("human", parent)
        );
        // Genetics screens (the gene reader), registered beside HumanClient's own.
        com.human.client.GeneticsClient.initialize();
        NeoForgeFluidClientInfo.install();

        // Oct 24 - the Create converters' turning gears. Only with Create installed, like the blocks themselves.
        if (net.neoforged.fml.ModList.get().isLoaded("create")) {
            com.human.neoforge.client.compat.create.HumanCreateClient.register(modBus);
        }
    }
}
