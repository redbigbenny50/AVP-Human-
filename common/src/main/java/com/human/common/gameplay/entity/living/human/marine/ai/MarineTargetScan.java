package com.human.common.gameplay.entity.living.human.marine.ai;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.common.gameplay.entity.living.human.marine.Marine;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * One marine's target scan: which enemies it can see, nearest first. Cheap rules run first, then survivors are
 * sight-checked nearest first, stopping at {@link #MAX_VISIBLE_TARGETS} in sight or {@link #MAX_SIGHT_CHECKS} raycasts.
 * Reused for {@link #SCAN_INTERVAL_TICKS} ticks (dropping dead targets), rescanned at once when hit or when the list
 * empties; scan ticks are staggered by entity id. Server thread only. Switched off by
 * {@code /gamerule humanMarineTargetScanCap false}.
 */
public final class MarineTargetScan {

    /** How long a scan's answer is reused: a quarter of a second. */
    public static final int SCAN_INTERVAL_TICKS = 5;

    /** Stop once this many enemies are known to be in sight. */
    public static final int MAX_VISIBLE_TARGETS = 6;

    /** And never spend more than this many sight raycasts on one scan, however many are hidden. */
    public static final int MAX_SIGHT_CHECKS = 12;

    private List<LivingEntity> targets = List.of();

    private boolean hasScanned;

    private int lastScanTick;

    private int lastHurtByMobTimestamp;

    /** A fresh scan state for one marine; its first read scans at once. */
    public MarineTargetScan() {}

    /**
     * {@return the enemies this marine can see, nearest first, at most {@link #MAX_VISIBLE_TARGETS}}
     *
     * @param marine     the marine this scan belongs to
     * @param isEligible every targeting rule EXCEPT line of sight - this class does the sight checks
     */
    public List<LivingEntity> sense(Marine marine, BiPredicate<Marine, LivingEntity> isEligible) {
        var now = marine.tickCount;

        // A facehugged marine sees nothing to shoot at (AbstractHuman.isFacehugged).
        if (com.human.common.gameplay.entity.living.human.AbstractHuman.isFacehugged(marine)) {
            targets = List.of();
            hasScanned = false;
            return targets;
        }

        if (hasScanned && lastScanTick == now) {
            return targets;
        }

        if (hasScanned && !isScanDue(marine, now)) {
            if (targets.isEmpty()) {
                return targets;
            }

            var stillThere = withoutTheDead(targets);

            // Rescan the moment a held list runs out so the next target is found now. A list that was already empty
            // waits
            // for the interval, or a quiet camp would scan every tick.
            if (!stillThere.isEmpty()) {
                targets = stillThere;
                return targets;
            }
        }

        targets = scan(marine, isEligible);
        hasScanned = true;
        lastScanTick = now;
        lastHurtByMobTimestamp = marine.getLastHurtByMobTimestamp();

        return targets;
    }

    private boolean isScanDue(Marine marine, int now) {
        // Hit since the last scan: answer at once.
        if (marine.getLastHurtByMobTimestamp() != lastHurtByMobTimestamp) {
            return true;
        }

        // The staggered slot, with a backstop in case the slot was skipped (the sensor is not read every tick).
        return Math.floorMod(now + marine.getId(), SCAN_INTERVAL_TICKS) == 0 || now - lastScanTick >= SCAN_INTERVAL_TICKS;
    }

    private static List<LivingEntity> scan(Marine marine, BiPredicate<Marine, LivingEntity> isEligible) {
        var eligible = new ArrayList<LivingEntity>();

        for (var candidate : marine.getEntitySenseCache().getByClass(LivingEntity.class)) {
            if (BLibEntityPredicates.isAlive(candidate) && isEligible.test(marine, candidate)) {
                eligible.add(candidate);
            }
        }

        if (eligible.isEmpty()) {
            return List.of();
        }

        eligible.sort(Comparator.comparingDouble(marine::distanceToSqr));

        var visible = new ArrayList<LivingEntity>(Math.min(eligible.size(), MAX_VISIBLE_TARGETS));
        var sightChecks = 0;

        for (var candidate : eligible) {
            if (visible.size() >= MAX_VISIBLE_TARGETS || sightChecks >= MAX_SIGHT_CHECKS) {
                break;
            }

            sightChecks++;

            if (marine.getSensing().hasLineOfSight(candidate)) {
                visible.add(candidate);
            }
        }

        return List.copyOf(visible);
    }

    private static List<LivingEntity> withoutTheDead(List<LivingEntity> held) {
        for (var target : held) {
            if (!BLibEntityPredicates.isAlive(target) || target.isRemoved()) {
                var survivors = new ArrayList<LivingEntity>(held.size());

                for (var other : held) {
                    if (BLibEntityPredicates.isAlive(other) && !other.isRemoved()) {
                        survivors.add(other);
                    }
                }

                return List.copyOf(survivors);
            }
        }

        return held;
    }
}
