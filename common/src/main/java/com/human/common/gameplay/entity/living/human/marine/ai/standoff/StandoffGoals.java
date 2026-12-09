package com.human.common.gameplay.entity.living.human.marine.ai.standoff;

import com.just.ai.goap.condition.expression.Expressions;
import com.just.ai.goap.goal.Goal;

public class StandoffGoals {

    /**
     * Keep fighting distance from the target. A separate goal from combat because its only action holds MOVE, while the
     * in-range combat action holds LOOK and USE_MAIN_HAND: disjoint masks, so the marine keeps firing while it gives
     * ground.
     */
    public static final Goal MAINTAIN_STANDOFF_GOAL = Goal.builder("MaintainStandoffGoal")
        .addPrecondition(StandoffSensors.SHOULD_MAINTAIN_STANDOFF.key(), Expressions.Boolean.isTrue())
        .addDesiredCondition(StandoffSensors.IS_AT_STANDOFF_DISTANCE.key().asDerived(), Expressions.Boolean.isTrue())
        .build();

    private StandoffGoals() {
        throw new UnsupportedOperationException();
    }
}
