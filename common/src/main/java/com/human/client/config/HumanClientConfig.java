package com.human.client.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Client-only display preferences from {@code config/avp_human-client.json}. Must never affect anything a server
 * decides, so nothing is synced. A missing or malformed file is not an error: defaults are used, and a missing one
 * is written for the player to edit.
 */
public final class HumanClientConfig {

    private static final String FILE_NAME = "avp_human-client.json";

    private static final String KEY_SMART_HUD_BOOT_ANIMATION = "smart_hud_boot_animation";

    private static final String KEY_SMART_HUD_OVERHEAT_FLICKER = "smart_hud_overheat_flicker";

    private static boolean smartHudBootAnimation = true;

    private static boolean smartHudOverheatFlicker = true;

    private static boolean loaded;

    /**
     * Both toggles exist because these two effects are the most likely to grate: the boot sweep on every weapon
     * swap, and the flicker during the overheat lockout.
     */
    public static boolean smartHudBootAnimation() {
        load();
        return smartHudBootAnimation;
    }

    public static boolean smartHudOverheatFlicker() {
        load();
        return smartHudOverheatFlicker;
    }

    /** Reads the file again after the settings screen changed it. */
    public static synchronized void reload() {
        loaded = false;
        load();
    }

    private static synchronized void load() {
        if (loaded) {
            return;
        }

        loaded = true;

        var path = configPath();

        if (path == null) {
            return;
        }

        try {
            if (Files.exists(path)) {
                var root = JsonParser.parseString(Files.readString(path));

                if (root.isJsonObject()) {
                    var object = root.getAsJsonObject();
                    smartHudBootAnimation = readBoolean(object, KEY_SMART_HUD_BOOT_ANIMATION, smartHudBootAnimation);
                    smartHudOverheatFlicker = readBoolean(object, KEY_SMART_HUD_OVERHEAT_FLICKER, smartHudOverheatFlicker);
                }
            }

            write(path);
        } catch (Exception exception) {
            // Cosmetic settings are never worth a crash. Defaults are already in the fields.
        }
    }

    private static boolean readBoolean(JsonObject object, String key, boolean fallback) {
        if (!object.has(key)) {
            return fallback;
        }

        var element = object.get(key);

        return element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean() ? element.getAsBoolean() : fallback;
    }

    private static void write(Path path) throws IOException {
        var object = new JsonObject();
        object.addProperty(KEY_SMART_HUD_BOOT_ANIMATION, smartHudBootAnimation);
        object.addProperty(KEY_SMART_HUD_OVERHEAT_FLICKER, smartHudOverheatFlicker);

        Files.createDirectories(path.getParent());
        Files.writeString(path, object.toString());
    }

    private static Path configPath() {
        var minecraft = Minecraft.getInstance();

        return minecraft == null ? null : minecraft.gameDirectory.toPath().resolve("config").resolve(FILE_NAME);
    }

    private HumanClientConfig() {
        throw new UnsupportedOperationException();
    }
}
