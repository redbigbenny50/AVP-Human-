package com.human.common.gameplay.entity.living.human.marine.ai.fall_back;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.blib.api.common.goap.v1.action.ActionMasks;
import com.blib.api.common.goap.v1.action.BLibAction;
import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.entity.living.human.marine.ai.fall_back.action.FallBackFromAttackTargetAction;
import com.just.ai.goap.action.Action;
import com.just.ai.goap.condition.expression.Expressions;

public class FallBackActions {

    /**
     * Backs away from whatever is charging while the gun runs dry. Takes only MOVE, so the combat plan keeps
     * firing alongside. "Is it charging" is a plan-time precondition only: at runtime it would end the plan at the
     * six-block charge distance, short of the eight it aims for. Low ammo and having a target are runtime, so the
     * retreat ends when the reload completes or the attacker dies.
     */
    public static final Action<Marine> FALL_BACK_FROM_ATTACK_TARGET = BLibAction.<Marine>builder("FallBackFromAttackTargetAction")
        .addMasks(ActionMasks.MOVE)
        .addPlanTimePrecondition(FallBackSensors.IS_ATTACK_TARGET_CHARGING.key(), Expressions.Boolean.isTrue())
        // Low on ammunition or fighting a tough enemy.
        .addPrecondition(FallBackSensors.SHOULD_WITHDRAW.key(), Expressions.Boolean.isTrue())
        .addPrecondition(GOAPSensors.HAS_ATTACK_TARGET.key(), Expressions.Boolean.isTrue())
        .addEffect(FallBackSensors.IS_AT_SAFE_DISTANCE.key().asDerived(), true)
        .withPerformCallback(FallBackFromAttackTargetAction::perform)
        .withFinishCallback(FallBackFromAttackTargetAction::onFinish)
        .build();

    private FallBackActions() {
        throw new UnsupportedOperationException();
    }
}
