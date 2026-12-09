package com.human.common.gameplay.entity.living.human;

import com.human.common.gameplay.cosmetic.CosmeticBunks;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;

import java.util.EnumSet;

/**
 * Humans with a claimed bunk sleep in it at night, where beds work, if {@link AbstractHuman#mayUseBunkNow} allows.
 * Added for every human; a marine's GOAP agent pauses meanwhile ({@link AbstractHuman#isBunking}). Wakes on a target,
 * on being hurt or a monster within {@value #DANGER_RADIUS} blocks, then waits {@value #WAKE_COOLDOWN_TICKS} ticks.
 * Holds MOVE, LOOK and JUMP so idle goals stand aside.
 */
public class BunkSleepGoal extends Goal {

    private static final double LIE_DOWN_DISTANCE_SQR = 2.25D;

    private static final int REPATH_INTERVAL_TICKS = 40;

    private static final double WALK_SPEED = 0.7D;

    public static final int DANGER_RADIUS = 8;

    public static final int WAKE_COOLDOWN_TICKS = 200;

    private final AbstractHuman human;

    /**
     * A bunk that cannot be reached is asked for less and less often: up to this many extra intervals between tries.
     */
    private static final int MAX_STALLED_BACKOFF = 4;

    private int repathCooldown;

    /** Tries in a row that did not bring the human at least a block closer to the bunk. */
    private int stalledRepaths;

    private double lastRepathDistanceSqr;

    private int dangerCheckCooldown;

    public BunkSleepGoal(AbstractHuman human) {
        this.human = human;
        setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        var bunk = human.getBunkPos();

        return bunk != null && human.isBunkTime() && human.mayUseBunkNow() && human.level().getGameTime() >= human.bunkWakeUntil()
            && CosmeticBunks.isBunkBed(human.level(), bunk);
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void start() {
        repathCooldown = 0;
        stalledRepaths = 0;
        lastRepathDistanceSqr = Double.MAX_VALUE;
        dangerCheckCooldown = 0;
        human.setBunking(true);
    }

    @Override
    public void stop() {
        if (human.isSleeping()) {
            human.stopSleeping();
        }

        human.getNavigation().stop();
        human.setBunking(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        var bunk = human.getBunkPos();

        if (bunk == null) {
            return;
        }

        if (--dangerCheckCooldown <= 0) {
            dangerCheckCooldown = 20;

            if (!human.level().getEntitiesOfClass(Monster.class, human.getBoundingBox().inflate(DANGER_RADIUS)).isEmpty()) {
                human.wakeFromBunk();
                return;
            }
        }

        if (human.isSleeping()) {
            human.getNavigation().stop();
            return;
        }

        var stand = CosmeticBunks.approach(human.level(), bunk);

        if (stand == null) {
            return;
        }

        var dx = human.getX() - (stand.getX() + 0.5D);
        var dz = human.getZ() - (stand.getZ() + 0.5D);

        if (dx * dx + dz * dz <= LIE_DOWN_DISTANCE_SQR && Math.abs(human.getY() - stand.getY()) < 1.5D) {
            human.getNavigation().stop();

            if (!CosmeticBunks.occupied(human.level(), bunk)) {
                human.startSleeping(bunk);
            }

            return;
        }

        // Re-path on the timer only, so an unreachable bunk doesn't cost a path search every tick. No progress since
        // the last try stretches the wait.
        if (--repathCooldown <= 0) {
            var distanceSqr = dx * dx + dz * dz;
            stalledRepaths = distanceSqr < lastRepathDistanceSqr - 1.0D ? 0 : Math.min(stalledRepaths + 1, MAX_STALLED_BACKOFF);
            lastRepathDistanceSqr = distanceSqr;
            repathCooldown = REPATH_INTERVAL_TICKS * (1 + stalledRepaths);
            human.getNavigation().moveTo(stand.getX() + 0.5D, stand.getY(), stand.getZ() + 0.5D, WALK_SPEED);
        }
    }
}
