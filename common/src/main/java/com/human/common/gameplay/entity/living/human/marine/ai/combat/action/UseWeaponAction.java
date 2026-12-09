package com.human.common.gameplay.entity.living.human.marine.ai.combat.action;

import com.human.common.gameplay.entity.living.human.marine.ai.combat.CombatSensors;
import com.just.ai.goap.action.Action;
import com.just.core.functional.option.Option;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public class UseWeaponAction {

    public static Action.Signal perform(Action.Context<? extends LivingEntity> context) {
        var worldState = context.getWorldState();
        var itemTargetOption = worldState.getOrDefault(CombatSensors.BEST_WEAPON.key(), Option.none());

        if (itemTargetOption.isNone()) {
            setAggressive(context, false);

            return Action.Signal.ABORT;
        }

        setAggressive(context, true);

        // Stamp it: the marine drops the aim pose itself once this stops running, because the GOAP library never calls
        // onFinish for a plan it replaces or abandons.
        if (context.getActor() instanceof com.human.common.gameplay.entity.living.human.marine.Marine marine) {
            marine.markWeaponUse();
        }

        return itemTargetOption.unwrap().strategy().execute(context);
    }

    public static void onFinish(Action.Context<? extends LivingEntity> context) {
        setAggressive(context, false);
    }

    /**
     * Drives vanilla's "aggressive" flag, which the renderer reads to raise the arms. Vanilla sets it only from its
     * attack goals, which marines don't use. Synched data, written only when it changes.
     */
    private static void setAggressive(Action.Context<? extends LivingEntity> context, boolean aggressive) {
        if (context.getActor() instanceof Mob mob && mob.isAggressive() != aggressive) {
            mob.setAggressive(aggressive);
        }
    }

    private UseWeaponAction() {
        throw new UnsupportedOperationException();
    }
}
