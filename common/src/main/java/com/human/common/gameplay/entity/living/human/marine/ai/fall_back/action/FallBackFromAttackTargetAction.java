package com.human.common.gameplay.entity.living.human.marine.ai.fall_back.action;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.blib.api.common.goap.v1.action.impl.MoveToPosAction;
import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.entity.living.human.marine.MarineMoveControl;
import com.just.ai.goap.StateKey;
import com.just.ai.goap.action.Action;
import com.just.ai.goap.state.Blackboard;
import com.just.core.functional.option.Option;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/**
 * Gives ground while the magazine runs out. First tries a backpedal: strafe inputs along the away-vector while still
 * facing the target, so {@code GunStrategy}'s aim survives. If the ground behind will not take it, falls back to a
 * pathfound retreat, which turns and runs. MOVE_TO is avoided while firing because it turns the body toward its
 * waypoint and fights {@code GunStrategy}'s per-tick {@code lookAt}.
 */
public class FallBackFromAttackTargetAction {

    private static final StateKey<Vec3> RETREAT_POSITION = StateKey.sensed("retreat_position");

    private static final StateKey<Integer> FAILED_RETREAT_ATTEMPTS = StateKey.sensed("failed_retreat_attempts");

    /**
     * How far out to look for somewhere to run when backpedalling is not an option. Generous, because the search is
     * random within ninety degrees of straight away and rarely lands on the exact bearing.
     */
    private static final int RETREAT_SEARCH_RADIUS_IN_BLOCKS = 12;

    private static final int RETREAT_SEARCH_Y_RANGE_IN_BLOCKS = 5;

    /** Slightly faster than a walk: giving ground, not fleeing. */
    private static final double RETREAT_SPEED_MODIFIER = 1.15;

    /**
     * How far behind the marine to test the footing before committing to a backpedal. Our own test: vanilla's
     * {@link net.minecraft.world.entity.ai.control.MoveControl} probe barely leaves the current block, and on a blocked
     * strafe it walks forward, into the attacker.
     */
    private static final double FOOTING_PROBE_DISTANCE_IN_BLOCKS = 1.5;

    /** Distance at which the current retreat position counts as reached and a fresh one is picked. */
    private static final double ARRIVAL_DISTANCE_IN_BLOCKS = 2.0;

    /**
     * Consecutive failures to move before the marine gives up retreating; cornered, it stands and fights and the
     * planner takes over.
     */
    private static final int MAXIMUM_FAILED_ATTEMPTS = 3;

    public static Action.Signal perform(Action.Context<? extends Marine> context) {
        var marine = context.getActor();
        var worldState = context.getWorldState();
        var blackboard = context.getBlackboard(Blackboard.Scope.ACTION);
        var attackTargetOption = worldState.getOrDefault(GOAPSensors.NEAREST_ATTACKABLE_TARGET.key(), Option.none());

        if (attackTargetOption.isNone()) {
            return Action.Signal.ABORT;
        }

        var attackTarget = (LivingEntity) attackTargetOption.unwrap();
        var awayDirectionOrNull = awayDirectionOrNull(marine, attackTarget);

        if (awayDirectionOrNull == null) {
            // Standing on top of each other. There is no meaningful direction to give ground in.
            return registerFailedAttempt(blackboard);
        }

        if (tryBackpedal(marine, awayDirectionOrNull)) {
            blackboard.set(FAILED_RETREAT_ATTEMPTS, 0);

            return Action.Signal.CONTINUE;
        }

        return runForIt(context, marine, attackTarget, blackboard);
    }

    public static void onFinish(Action.Context<? extends Marine> context) {
        MoveToPosAction.onFinish(context);
    }

    /**
     * Moves along the away-vector without altering the marine's facing. The world-space vector is resolved against the
     * current yaw, so it works whatever the marine is looking at.
     *
     * @return whether the backpedal was taken.
     */
    private static boolean tryBackpedal(Marine marine, Vec3 awayDirection) {
        if (!(marine.getMoveControl() instanceof MarineMoveControl moveControl) || !hasFooting(marine, awayDirection)) {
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

        moveControl.strafe(forwardInput, strafeInput, RETREAT_SPEED_MODIFIER);

        return true;
    }

    /**
     * The pathfound fallback: vanilla's flee search (as AvoidEntityGoal uses), a random spot within ninety degrees of
     * directly away that the navigation can stand on and carries no malus, so ledges, lava and fire are screened out.
     */
    private static Action.Signal runForIt(
        Action.Context<? extends Marine> context,
        Marine marine,
        LivingEntity attackTarget,
        Blackboard blackboard
    ) {
        var retreatPositionOrNull = blackboard.getOrNull(RETREAT_POSITION);

        if (retreatPositionOrNull == null || shouldPickNewRetreatPosition(marine, attackTarget, retreatPositionOrNull)) {
            retreatPositionOrNull = DefaultRandomPos.getPosAway(
                marine,
                RETREAT_SEARCH_RADIUS_IN_BLOCKS,
                RETREAT_SEARCH_Y_RANGE_IN_BLOCKS,
                attackTarget.position()
            );

            if (retreatPositionOrNull == null) {
                return registerFailedAttempt(blackboard);
            }

            blackboard.set(RETREAT_POSITION, retreatPositionOrNull);
        }

        return switch (MoveToPosAction.perform(context, retreatPositionOrNull, RETREAT_SPEED_MODIFIER)) {
            case FINISHED, MOVING -> {
                blackboard.set(FAILED_RETREAT_ATTEMPTS, 0);

                yield Action.Signal.CONTINUE;
            }
            // Somewhere unreachable was chosen. Park the retreat position on the marine so the arrival test forces a
            // fresh pick next tick.
            case NO_PATH -> {
                blackboard.set(RETREAT_POSITION, marine.position());

                yield registerFailedAttempt(blackboard);
            }
        };
    }

    /**
     * The horizontal unit vector from the target to the marine, or null when they are effectively in the same place.
     */
    private static Vec3 awayDirectionOrNull(Marine marine, LivingEntity attackTarget) {
        var offset = marine.position().subtract(attackTarget.position());
        var horizontalOffset = new Vec3(offset.x, 0.0, offset.z);

        return horizontalOffset.lengthSqr() < 1.0E-4
            ? null
            : horizontalOffset.normalize();
    }

    private static boolean hasFooting(Marine marine, Vec3 awayDirection) {
        var probe = marine.position().add(awayDirection.scale(FOOTING_PROBE_DISTANCE_IN_BLOCKS));
        var probePos = BlockPos.containing(probe.x, marine.getY(), probe.z);

        return WalkNodeEvaluator.getPathTypeStatic(marine, probePos) == PathType.WALKABLE;
    }

    /**
     * A stored retreat position stops being useful once reached, or once the target has chased past it - running to a
     * spot no further from the attacker would be worse than standing still.
     */
    private static boolean shouldPickNewRetreatPosition(Marine marine, LivingEntity attackTarget, Vec3 retreatPosition) {
        if (marine.distanceToSqr(retreatPosition) <= ARRIVAL_DISTANCE_IN_BLOCKS * ARRIVAL_DISTANCE_IN_BLOCKS) {
            return true;
        }

        return attackTarget.distanceToSqr(retreatPosition) <= attackTarget.distanceToSqr(marine.position());
    }

    private static Action.Signal registerFailedAttempt(Blackboard blackboard) {
        var failedAttempts = blackboard.getOrDefault(FAILED_RETREAT_ATTEMPTS, 0) + 1;

        blackboard.set(FAILED_RETREAT_ATTEMPTS, failedAttempts);

        return failedAttempts >= MAXIMUM_FAILED_ATTEMPTS
            ? Action.Signal.ABORT
            : Action.Signal.CONTINUE;
    }

    private FallBackFromAttackTargetAction() {
        throw new UnsupportedOperationException();
    }
}
