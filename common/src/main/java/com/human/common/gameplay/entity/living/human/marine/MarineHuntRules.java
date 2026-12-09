package com.human.common.gameplay.entity.living.human.marine;

import com.human.common.gameplay.entity.living.human.AbstractHuman;
import com.human.common.registry.tag.HumanEntityTypeTags;
import com.human.compatibility.avp_alien.AlienCaptives;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

/**
 * Which creatures a marine treats as hostile without being told, so third-party monsters and bosses are hunted on
 * sight: anything that is an {@code Enemy}, in the MONSTER spawn category, or in {@code c:bosses}.
 * <p>
 * Excluded: other humans, {@code avp_human:ignored_by_marines} (ships with the yautja, fought only when they attack or
 * target uncloaked), tamed or owned mobs, neutral mobs that are not angry, and captives carried by a xenomorph.
 */
public final class MarineHuntRules {

    /** The NeoForge/Fabric convention boss tag, named by string so nothing loader-specific is needed. */
    private static final TagKey<EntityType<?>> CONVENTION_BOSSES = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("c", "bosses")
    );

    private MarineHuntRules() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return whether a marine may hunt {@code entity} on sight} - the hated-by-marines tag OR the generic hostile
     * rule, minus every exclusion. Line of sight and the cloak are the caller's business.
     */
    public static boolean isHuntedOnSight(LivingEntity entity) {
        if (isExcluded(entity, true)) {
            return false;
        }

        return entity.getType().is(HumanEntityTypeTags.HATED_BY_MARINES) || isGenericallyHostile(entity);
    }

    /**
     * The smart-gun HUD's version: the same rule and exclusions except the marine ignore list, so the HUD still boxes
     * an uncloaked yautja.
     */
    public static boolean isHostileForTargeting(LivingEntity entity) {
        return !isExcluded(entity, false) && isGenericallyHostile(entity);
    }

    private static boolean isGenericallyHostile(LivingEntity entity) {
        return entity instanceof Enemy
            || entity.getType().getCategory() == MobCategory.MONSTER
            || entity.getType().is(CONVENTION_BOSSES);
    }

    private static boolean isExcluded(LivingEntity entity, boolean applyMarineIgnoreList) {
        if (entity instanceof Player || entity instanceof AbstractHuman) {
            return true;
        }

        if (applyMarineIgnoreList && entity.getType().is(HumanEntityTypeTags.IGNORED_BY_MARINES)) {
            return true;
        }

        if (entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) {
            return true;
        }

        if (entity instanceof NeutralMob neutral && !neutral.isAngry()) {
            return true;
        }

        return AlienCaptives.isCarriedOff(entity);
    }
}
