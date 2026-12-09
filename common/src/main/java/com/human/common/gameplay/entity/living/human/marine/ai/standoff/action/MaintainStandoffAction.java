package com.human.common.gameplay.entity.living.human.marine.ai.standoff.action;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.entity.living.human.marine.MarineMoveControl;
import com.human.common.gameplay.entity.living.human.marine.ai.standoff.StandoffSensors;
import com.just.ai.goap.action.Action;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * Backs off just far enough to keep fighting from outside the enemy's reach: hit, give ground as it closes, hit again.
 * Movement is a strafe, never a path, because strafing leaves {@code yRot} alone so the marine keeps facing and
 * attacking its target.
 */
public class MaintainStandoffAction {

    /**
     * Unhurried: holding distance while fighting, not fleeing. A full sprint backwards would open the range further
     * than the weapon wants.
     */
    private static final double STANDOFF_SPEED_MODIFIER = 0.8;

    /** How far ahead the ground is checked before committing to a step. */
    private static final double FOOTING_PROBE_DISTANCE_IN_BLOCKS = 1.5;

    /**
     * How far the ground behind may drop and still be stepped onto. The probe looks down from the intended spot for
     * footing within this many blocks; if there is none, the marine stands its ground, which is what it did before this
     * behaviour existed.
     */
    private static final int MAXIMUM_SAFE_DROP_IN_BLOCKS = 1;

    public static Action.Signal perform(Action.Context<? extends Marine> context) {
        var marine = context.getActor();
        var attackTarget = StandoffSensors.computeStandoffOrNull(marine, context.getWorldState(), 0.0);

        if (attackTarget == null) {
            // Already at distance, or nothing to hold distance from. The effect is satisfied and the plan completes.
            return Action.Signal.CONTINUE;
        }

        var awayDirection = computeAwayDirectionOrNull(marine, attackTarget);

        if (awayDirection == null) {
            return Action.Signal.CONTINUE;
        }

        tryStepBack(marine, awayDirection);

        return Action.Signal.CONTINUE;
    }

    public static void onFinish(Action.Context<? extends Marine> context) {
        var marine = context.getActor();

        marine.setZza(0.0F);
        marine.setXxa(0.0F);
    }

    /**
     * @return whether the step was taken. False means the ground behind failed the check and the marine holds position.
     */
    private static boolean tryStepBack(Marine marine, Vec3 awayDirection) {
        if (!(marine.getMoveControl() instanceof MarineMoveControl moveControl) || !hasSafeFooting(marine, awayDirection)) {
            return false;
        }

        // Navigation would set a wanted position later this tick and put the move control back into MOVE_TO, undoing
        // the strafe before it is ever consumed.
        marine.getNavigation().stop();

        var yawInRadians = marine.getYRot() * Mth.DEG_TO_RAD;
        var sinYaw = Mth.sin(yawInRadians);
        var cosYaw = Mth.cos(yawInRadians);
        var forwardInput = (float) (awayDirection.z * cosYaw - awayDirection.x * sinYaw);
        var strafeInput = (float) (awayDirection.x * cosYaw + awayDirection.z * sinYaw);

        moveControl.strafe(forwardInput, strafeInput, STANDOFF_SPEED_MODIFIER);
        marine.markStandoff(); // the marine zeroes the strafe itself once this stops (Marine.tick)

        return true;
    }

    /**
     * Whether there is ground behind the marine it can step onto and get back from. {@code getPathTypeStatic} returns
     * WALKABLE only for an open block over a solid one, so a level step passes first; otherwise the probe walks down,
     * up to {@value #MAXIMUM_SAFE_DROP_IN_BLOCKS} block. Lava and fire fail for free, having their own path types.
     */
    private static boolean hasSafeFooting(Marine marine, Vec3 awayDirection) {
        var probe = marine.position().add(awayDirection.scale(FOOTING_PROBE_DISTANCE_IN_BLOCKS));
        var probePos = BlockPos.containing(probe.x, marine.getY(), probe.z);

        for (var dropInBlocks = 0; dropInBlocks <= MAXIMUM_SAFE_DROP_IN_BLOCKS; dropInBlocks++) {
            if (WalkNodeEvaluator.getPathTypeStatic(marine, probePos.below(dropInBlocks)) == PathType.WALKABLE) {
                return true;
            }
        }

        return false;
    }

    /**
     * Straight away from the target, flattened: a marine cannot back away upward, and the vertical part would only tilt
     * the strafe inputs.
     */
    private static Vec3 computeAwayDirectionOrNull(Marine marine, LivingEntity attackTarget) {
        var horizontalOffset = new Vec3(
            marine.getX() - attackTarget.getX(),
            0.0,
            marine.getZ() - attackTarget.getZ()
        );

        return horizontalOffset.lengthSqr() < 1.0E-4
            ? null
            : horizontalOffset.normalize();
    }

    private MaintainStandoffAction() {
        throw new UnsupportedOperationException();
    }
}
