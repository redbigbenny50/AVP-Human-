package com.human.client.render.entity;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Every W-Y soldier jumpsuit texture per sex, like ColonistOutfits for the {@code weyland_yutani_employee} folder. New
 * textures in {@code textures/entity/weyland_yutani_employee/<male|female>/outfit/} join with no code; sorted so every
 * client picks the same one for a soldier.
 */
public final class WeylandYutaniEmployeeOutfits {

    private static List<ResourceLocation> male = List.of();

    private static List<ResourceLocation> female = List.of();

    private static Object listedFor;

    private WeylandYutaniEmployeeOutfits() {}

    /** Relists on the next request; called after a resource reload (HumanClientCacheReset). */
    public static synchronized void forget() {
        listedFor = null;
    }

    public static synchronized List<ResourceLocation> forSex(boolean isMale) {
        var manager = Minecraft.getInstance().getResourceManager();

        if (listedFor != manager) {
            male = list(manager, "male");
            female = list(manager, "female");
            listedFor = manager;
        }

        return isMale ? male : female;
    }

    private static List<ResourceLocation> list(net.minecraft.server.packs.resources.ResourceManager manager, String sex) {
        var found = new ArrayList<ResourceLocation>();

        for (
            var location : manager.listResources(
                "textures/entity/weyland_yutani_employee/" + sex + "/outfit",
                path -> path.getPath().endsWith(".png")
            ).keySet()
        ) {
            if (location.getNamespace().equals(com.human.Human.MOD_ID)) {
                found.add(location);
            }
        }

        found.sort(Comparator.comparing(ResourceLocation::toString));

        return List.copyOf(found);
    }
}
