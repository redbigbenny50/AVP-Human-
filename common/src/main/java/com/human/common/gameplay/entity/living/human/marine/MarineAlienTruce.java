package com.human.common.gameplay.entity.living.human.marine;

import com.human.common.gameplay.entity.living.human.marine.squad.MarineSquads;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * The marine/yautja truce against the aliens. A USCM marine within {@value #CONTACT_RADIUS} blocks of a hostile
 * xenomorph (or fighting one) is in contact; until {@value #TRUCE_SECONDS} seconds after the last contact it and its
 * squad don't target, shoot through or retaliate against yautja. Players aren't part of it. avp_predator runs the
 * mirror image, so neither mod needs the other. Costs one box query per marine per second.
 */
public final class MarineAlienTruce {

    /** How close a xenomorph has to be to count as contact, in blocks. */
    public static final double CONTACT_RADIUS = 24.0;

    /** How long the truce lasts after the last contact, in seconds. */
    public static final int TRUCE_SECONDS = 90;

    /** The same, in ticks. */
    public static final int TRUCE_TICKS = TRUCE_SECONDS * 20;

    private MarineAlienTruce() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return whether {@code entity} is a yautja} By registry id, so avp_predator does not have to be installed.
     *
     * @param entity the entity
     */
    public static boolean isYautja(Entity entity) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());

        return "avp_predator".equals(key.getNamespace()) && key.getPath().contains("yautja");
    }

    /**
     * {@return whether {@code entity} is a xenomorph that counts as contact} A live avp_alien mob the marines would
     * hunt - so not a captive, an owned one or an egg.
     *
     * @param entity the candidate
     */
    public static boolean isHostileXeno(LivingEntity entity) {
        if (!entity.isAlive()) {
            return false;
        }

        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());

        return "avp_alien".equals(key.getNamespace())
            && !key.getPath().contains("ovomorph")
            && MarineHuntRules.isHuntedOnSight(entity);
    }

    /**
     * Contact is a xenomorph nearby, or a nearby yautja that is fighting one. Each side measures from where it stands,
     * so seeing the other side fight the aliens counts too.
     */
    private static boolean isContact(LivingEntity entity) {
        return isHostileXeno(entity)
            || (isYautja(entity)
                && entity instanceof net.minecraft.world.entity.Mob mob
                && mob.getTarget() != null
                && isXeno(mob.getTarget()));
    }

    private static boolean isXeno(Entity entity) {
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType());

        return "avp_alien".equals(key.getNamespace()) && !key.getPath().contains("ovomorph");
    }

    /**
     * Refreshes this marine's contact, about once a second (called from the marine's field-craft tick).
     *
     * @param marine the marine
     */
    public static void tick(Marine marine) {
        // W-Y soldiers never join the truce, so they skip the contact search altogether.
        if (!takesPart(marine)) {
            return;
        }

        var now = marine.level().getGameTime();
        var target = marine.getTarget();
        var contact = target != null && isHostileXeno(target);

        if (!contact) {
            contact = !marine.level()
                .getEntitiesOfClass(
                    LivingEntity.class,
                    marine.getBoundingBox().inflate(CONTACT_RADIUS),
                    MarineAlienTruce::isContact
                )
                .isEmpty();
        }

        if (!contact) {
            return;
        }

        marine.setAlienTruceUntil(now + TRUCE_TICKS);
        MarineSquads.noteAlienContact(marine, now + TRUCE_TICKS);

        // A yautja it was fighting is let go - unless that yautja is still going after marines (see spares).
        if (target != null && spares(marine, target)) {
            marine.setTarget(null);
        }
    }

    /**
     * {@return whether this marine is honouring the truce right now} Its own contact or its squad's.
     *
     * @param marine the marine
     */
    public static boolean isActive(Marine marine) {
        if (!takesPart(marine)) {
            return false;
        }

        var now = marine.level().getGameTime();

        return now < marine.alienTruceUntil() || now < MarineSquads.alienContactUntil(marine);
    }

    /**
     * {@return whether the truce spares {@code other} from this marine} True for a yautja while the truce holds, unless
     * that yautja has a marine as its target: avp_predator drops marine targets during the truce, so one that keeps one
     * isn't honouring it.
     *
     * @param marine the marine
     * @param other  the candidate
     */
    public static boolean spares(Marine marine, Entity other) {
        if (!isYautja(other) || !isActive(marine)) {
            return false;
        }

        return !(other instanceof net.minecraft.world.entity.Mob mob
            && mob.getTarget() != null
            && isMarine(mob.getTarget()));
    }

    /**
     * A USCM soldier (marine or tactical marine) or a marine dog: a yautja going after one of these is not honouring
     * the truce. W-Y soldiers are outside the truce, so hunting one doesn't break it.
     */
    private static boolean isMarine(Entity entity) {
        return (entity instanceof Marine soldier && takesPart(soldier))
            || entity instanceof com.human.common.gameplay.entity.living.dog.MarineDog;
    }

    /** Whether this soldier's faction joins the truce (SoldierFactions: USCM yes, Weyland-Yutani no). */
    private static boolean takesPart(Marine marine) {
        return com.human.common.gameplay.entity.living.human.soldier.SoldierFactions.of(marine.faction()).joinsAlienTruce();
    }
}
