package com.human.common.gameplay.entity.living.human.marine.sentry;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The coarse groups a sentry's target filter uses. Mostly vanilla's {@link MobCategory}, which every modded entity
 * declares, so filters keep working in any modpack. MISC (boats, armour stands, frames) and AXOLOTLS are left out;
 * {@link #PLAYERS} is ours, since players fall under MISC.
 */
public enum SentryTargetCategory {

    MONSTERS("monsters", MobCategory.MONSTER),
    ANIMALS("animals", MobCategory.CREATURE),
    AMBIENT("ambient", MobCategory.AMBIENT),
    WATER_ANIMALS("water_animals", MobCategory.WATER_CREATURE),
    WATER_AMBIENT("water_ambient", MobCategory.WATER_AMBIENT),
    UNDERGROUND_WATER("underground_water", MobCategory.UNDERGROUND_WATER_CREATURE),
    PLAYERS("players", null);

    private final String id;

    private final @Nullable MobCategory mobCategory;

    SentryTargetCategory(String id, @Nullable MobCategory mobCategory) {
        this.id = id;
        this.mobCategory = mobCategory;
    }

    public String getId() {
        return id;
    }

    /** The translation key for this category's checkbox label. */
    public String getTranslationKey() {
        return "gui.avp.marine.sentry.category." + id;
    }

    public boolean matches(Entity entity) {
        if (mobCategory == null) {
            return entity instanceof Player;
        }

        // Players are excluded: they would otherwise match MobCategory.MISC via their type.
        return !(entity instanceof Player) && entity.getType().getCategory() == mobCategory;
    }

    public static @Nullable SentryTargetCategory byId(String id) {
        for (var category : values()) {
            if (category.id.equals(id)) {
                return category;
            }
        }

        return null;
    }
}
