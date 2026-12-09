package com.human.common.gameplay.entity.living.human.marine.ai.fall_back;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import net.minecraft.world.entity.LivingEntity;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Tracks whether a marine's target is a tough enemy: fought for {@value #TOUGH_AFTER_TICKS} ticks and still at
 * {@value #TOUGH_HEALTH_FRACTION} or more of its starting health. A fight resets when the target changes or the marine
 * has not fired for {@value #STALE_AFTER_TICKS} ticks. Server thread only; weak-keyed so removed marines are not held.
 */
public final class MarineEngagement {

    /** Two seconds of fighting the same target. */
    public static final int TOUGH_AFTER_TICKS = 40;

    /** "Not dropping": still at half or more of the health it had when the fight began. */
    public static final float TOUGH_HEALTH_FRACTION = 0.5F;

    /** Three seconds without a shot ends the fight. */
    public static final int STALE_AFTER_TICKS = 60;

    private static final Map<Marine, Engagement> ENGAGEMENTS = new WeakHashMap<>();

    private MarineEngagement() {}

    /** {@return true when {@code target} is a tough enemy for this marine right now} */
    public static boolean isTough(Marine marine, LivingEntity target) {
        if (marine.level().isClientSide()) {
            return false;
        }

        var now = marine.tickCount;
        var engagement = ENGAGEMENTS.get(marine);

        if (engagement != null && (engagement.targetId != target.getId() || now - engagement.lastFiringTick > STALE_AFTER_TICKS)) {
            engagement = null;
        }

        if (engagement == null) {
            if (!marine.isAggressive()) {
                ENGAGEMENTS.remove(marine);
                return false; // Not shooting at it yet: no fight has started.
            }

            ENGAGEMENTS.put(marine, new Engagement(target.getId(), now, target.getHealth()));
            return false;
        }

        if (marine.isAggressive()) {
            engagement.lastFiringTick = now;
        }

        return now - engagement.startTick >= TOUGH_AFTER_TICKS
            && target.getHealth() >= engagement.startHealth * TOUGH_HEALTH_FRACTION;
    }

    private static final class Engagement {

        private final int targetId;

        private final int startTick;

        private final float startHealth;

        private int lastFiringTick;

        private Engagement(int targetId, int startTick, float startHealth) {
            this.targetId = targetId;
            this.startTick = startTick;
            this.startHealth = startHealth;
            this.lastFiringTick = startTick;
        }
    }
}
