package com.human.common.gameplay.entity.living.human.marine.ai.sentry;

import com.human.common.gameplay.entity.living.human.marine.ai.fall_back.FallBackSensors;
import com.just.ai.goap.condition.expression.Expressions;
import com.just.ai.goap.goal.Goal;

public class SentryGoals {

    /**
     * Come back to the guarded point after straying too far. Excluded during a withdrawal, which also claims MOVE; without
     * that the two trade it tick by tick and the marine jitters. It walks back once the withdrawal ends.
     */
    public static final Goal RETURN_TO_POST_GOAL = Goal.builder("ReturnToPostGoal")
        .addPrecondition(SentrySensors.IS_AWAY_FROM_POST.key(), Expressions.Boolean.isTrue())
        .addPrecondition(FallBackSensors.IS_FALLING_BACK.key(), Expressions.Boolean.isFalse())
        .addDesiredCondition(SentrySensors.IS_AT_POST.key().asDerived(), Expressions.Boolean.isTrue())
        .build();

    private SentryGoals() {
        throw new UnsupportedOperationException();
    }
}
