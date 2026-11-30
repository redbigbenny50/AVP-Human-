package com.human.client.config;

import com.blib.api.BLibAPI;
import com.blib.api.common.settings.v1.JsonFileSettings;
import com.blib.api.common.settings.v1.SettingsSection;

import java.util.List;

/**
 * Nov 30 - the player's own avp_human options ({@code config/avp_human-client.json}) on the settings screen's MY
 * SETTINGS tab.
 */
public final class HumanClientSettings {

    private static final JsonFileSettings FILE = new JsonFileSettings(
        () -> BLibAPI.getGameDirectory().resolve("config").resolve("avp_human-client.json"),
        HumanClientConfig::reload
    );

    private HumanClientSettings() {}

    public static List<SettingsSection> sections() {
        return List.of(
            new SettingsSection(
                "SMART HUD",
                List.of(
                    FILE.bool("boot", "Boot Animation", "smart_hud_boot_animation", true)
                        .describe(
                            "The smart gun's targeting display plays a short start-up sweep when you draw the gun. Off: it appears at once, which is easier if you swap weapons a lot."
                        ),
                    FILE.bool("flicker", "Overheat Flicker", "smart_hud_overheat_flicker", true)
                        .describe(
                            "The targeting display flickers while the gun is locked out from overheating. Off: it stays steady. Turn it off if flicker bothers you."
                        )
                )
            )
        );
    }
}
