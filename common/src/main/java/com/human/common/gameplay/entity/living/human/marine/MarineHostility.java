package com.human.common.gameplay.entity.living.human.marine;

import com.human.common.gameplay.entity.living.dog.MarineDog;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * Decides when two marines stop being allies. Marines never shoot each other until one side engages the other (attacks
 * or aims at it); then those two sides treat each other as targets.
 * <p>
 * A side is a leader and everyone working for them, or a single unhired marine. Nothing is stored: it reads vanilla
 * combat fields that clear on their own, so when the fight stops the sides go back to ignoring each other.
 */
public class MarineHostility {

    /** Whether these two have fallen out. Only meaningful between members of the marine outfit. */
    public static boolean hasBrokenAlliance(Entity source, Entity target) {
        if (!(source instanceof LivingEntity livingSource) || !(target instanceof LivingEntity livingTarget)) {
            return false;
        }

        var sourceSide = sideOf(livingSource);
        var targetSide = sideOf(livingTarget);

        if (sourceSide == null || targetSide == null || Objects.equals(sourceSide, targetSide)) {
            // Same outfit, or something that has no side at all. Never hostile.
            return false;
        }

        // Factions at war are enemies on sight, no engagement needed. Every pair is neutral until the faction system
        // says otherwise, so for now this changes nothing.
        if (com.human.common.gameplay.entity.living.human.soldier.HumanFactionRelations.areHostile(livingSource, livingTarget)) {
            return true;
        }

        return hasEngaged(livingSource, targetSide)
            || hasEngaged(livingTarget, sourceSide)
            || leaderHasEngaged(livingSource, targetSide)
            || leaderHasEngaged(livingTarget, sourceSide);
    }

    /**
     * Whether this one has hit, been hit by, or is aiming at the given side. Aiming counts so a squad does not wait for
     * the first shot at its leader.
     */
    private static boolean hasEngaged(LivingEntity entity, UUID otherSide) {
        if (isOnSide(entity.getLastHurtByMob(), otherSide) || isOnSide(entity.getLastHurtMob(), otherSide)) {
            return true;
        }

        return entity instanceof Mob mob && isOnSide(mob.getTarget(), otherSide);
    }

    /** The same question asked of whoever this one works for: a leader picking a fight commits everyone they hired. */
    private static boolean leaderHasEngaged(LivingEntity entity, UUID otherSide) {
        if (!(entity instanceof Marine marine)) {
            return false;
        }

        var leaderOption = marine.getLeader();

        if (leaderOption.isNone() || !(leaderOption.unwrap() instanceof LivingEntity leader)) {
            return false;
        }

        return isOnSide(leader.getLastHurtByMob(), otherSide) || isOnSide(leader.getLastHurtMob(), otherSide);
    }

    /**
     * The side an entity belongs to: its leader if it has one, otherwise itself. Null for anything outside the outfit.
     */
    private static @Nullable UUID sideOf(Entity entity) {
        if (entity instanceof Marine marine) {
            // Allegiance, so an unhired patrol still reads as one side: employer if hired, else squad leader.
            return marine.getAllegianceUUID().unwrapOr(marine.getUUID());
        }

        if (entity instanceof MarineDog marineDog) {
            // A dog belongs to its marine, and through it to that marine's leader.
            var owner = marineDog.getOwner();

            return owner instanceof Marine ownerMarine
                ? sideOf(ownerMarine)
                : marineDog.getOwnerUUID();
        }

        return null;
    }

    /**
     * Whether a candidate belongs to the given side - either as its leader in person, or as one of its marines.
     */
    private static boolean isOnSide(@Nullable Entity candidate, UUID side) {
        if (candidate == null) {
            return false;
        }

        if (Objects.equals(candidate.getUUID(), side)) {
            return true;
        }

        return Objects.equals(sideOf(candidate), side);
    }

    private MarineHostility() {
        throw new UnsupportedOperationException();
    }
}
