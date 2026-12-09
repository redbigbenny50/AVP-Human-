package com.human.common.gameplay.entity.living.human.marine.ai.follow_leader;

import com.human.common.gameplay.entity.living.human.marine.ai.fall_back.FallBackSensors;
import com.human.common.gameplay.entity.living.human.marine.ai.standoff.StandoffSensors;
import com.just.ai.goap.condition.expression.Expressions;
import com.just.ai.goap.goal.Goal;

public class FollowLeaderGoals {

    /**
     * Excludes falling back on purpose: following and withdrawing both claim the MOVE mask, and a marine in a fight is
     * rarely within three blocks of its leader, so the two would trade the mask tick by tick and gain no ground.
     */
    public static final Goal STAY_CLOSE_TO_LEADER_GOAL = Goal.builder("StayCloseToLeaderGoal")
        .addPrecondition(FallBackSensors.IS_FALLING_BACK.key(), Expressions.Boolean.isFalse())
        // Same reason: holding fighting distance also claims MOVE.
        .addPrecondition(StandoffSensors.SHOULD_MAINTAIN_STANDOFF.key(), Expressions.Boolean.isFalse())
        .addPrecondition(FollowLeaderSensors.IS_CLOSE_TO_LEADER.key(), Expressions.Boolean.isFalse())
        .addDesiredCondition(FollowLeaderSensors.IS_CLOSE_TO_LEADER.key().asDerived(), Expressions.Boolean.isTrue())
        .build();

    private FollowLeaderGoals() {
        throw new UnsupportedOperationException();
    }
}
