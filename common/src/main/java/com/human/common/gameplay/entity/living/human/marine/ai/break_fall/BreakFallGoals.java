package com.human.common.gameplay.entity.living.human.marine.ai.break_fall;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.just.ai.goap.condition.expression.Expressions;
import com.just.ai.goap.goal.Goal;

public class BreakFallGoals {

    /** Break a fall that would hurt by placing water from a bucket at the landing spot. */
    public static final Goal BREAK_FALL_GOAL = Goal.builder("BreakFallGoal")
        .addPrecondition(BreakFallSensors.SHOULD_BREAK_FALL.key(), Expressions.Boolean.isTrue())
        .addDesiredCondition(GOAPSensors.IS_ON_GROUND.key().asDerived(), Expressions.Boolean.isTrue())
        .build();

    private BreakFallGoals() {
        throw new UnsupportedOperationException();
    }
}
