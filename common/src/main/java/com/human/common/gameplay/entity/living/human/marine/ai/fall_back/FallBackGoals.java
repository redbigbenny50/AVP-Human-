package com.human.common.gameplay.entity.living.human.marine.ai.fall_back;

import com.just.ai.goap.condition.expression.Expressions;
import com.just.ai.goap.goal.Goal;

public class FallBackGoals {

    /**
     * Give ground while the magazine is nearly out and something is charging. A separate goal from combat on
     * purpose: its action holds only MOVE while combat holds LOOK and USE_MAIN_HAND, so BLib runs both plans at once
     * and the marine keeps firing while it backs up.
     */
    public static final Goal FALL_BACK_GOAL = Goal.builder("FallBackGoal")
        .addPrecondition(FallBackSensors.SHOULD_FALL_BACK.key(), Expressions.Boolean.isTrue())
        .addDesiredCondition(FallBackSensors.IS_AT_SAFE_DISTANCE.key().asDerived(), Expressions.Boolean.isTrue())
        .build();

    private FallBackGoals() {
        throw new UnsupportedOperationException();
    }
}
