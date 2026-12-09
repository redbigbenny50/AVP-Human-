package com.human.common.gameplay.entity.living.human.marine.ai.fall_back;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.entity.living.human.marine.ai.combat.CombatSensors;
import com.human.common.gameplay.item.GunItem;
import com.human.common.registry.init.HumanDataComponents;
import com.just.ai.goap.StateKey;
import com.just.ai.goap.sensor.Sensor;
import com.just.ai.goap.sensor.Sensors;
import com.just.core.functional.option.Option;
import net.minecraft.world.entity.LivingEntity;

public class FallBackSensors {

    /**
     * Fraction of a magazine below which a marine starts giving ground. Higher than {@code GunStrategy}'s reload
     * trigger (0.10F) so it opens distance before the reload starts instead of stepping once and standing still.
     */
    public static final float LOW_AMMUNITION_THRESHOLD = 0.25F;

    /**
     * How close an attack target has to be to count as charging. An absolute distance, so a sniper trading shots at
     * range has no reason to retreat.
     */
    public static final double CHARGE_DISTANCE_IN_BLOCKS = 6.0;

    /**
     * Separation the marine is trying to open up: well inside every weapon's range, so withdrawing never pushes the
     * target out of range and flips the combat plan back to one that claims the MOVE mask.
     */
    public static final double SAFE_DISTANCE_IN_BLOCKS = 8.0;

    private static final double CHARGE_DISTANCE_SQR = CHARGE_DISTANCE_IN_BLOCKS * CHARGE_DISTANCE_IN_BLOCKS;

    private static final double SAFE_DISTANCE_SQR = SAFE_DISTANCE_IN_BLOCKS * SAFE_DISTANCE_IN_BLOCKS;

    /**
     * Whether the gun actually in the marine's hands is running dry.
     */
    public static final Sensor.Mono<Marine, Boolean> IS_LOW_ON_AMMUNITION = Sensors.lazyCompose(
        StateKey.sensed("is_low_on_ammunition"),
        (marine, worldState) -> {
            var equippedWeaponOption = worldState.getOrDefault(CombatSensors.BEST_WEAPON_IN_HANDS.key(), Option.none());

            if (equippedWeaponOption.isNone()) {
                return false;
            }

            var itemStack = marine.getItemBySlot(equippedWeaponOption.unwrap().itemTarget().equipmentSlot());

            if (!(itemStack.getItem() instanceof GunItem gunItem)) {
                return false;
            }

            var currentAmmunition = itemStack.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0);
            var maximumAmmunition = gunItem.getGunConfig().maximumAmmunition();

            return currentAmmunition < maximumAmmunition * LOW_AMMUNITION_THRESHOLD;
        }
    );

    /**
     * Whether something is close enough to be bearing down on the marine.
     */
    public static final Sensor.Mono<Marine, Boolean> IS_ATTACK_TARGET_CHARGING = Sensors.lazyCompose(
        StateKey.sensed("is_attack_target_charging"),
        (marine, worldState) -> {
            var attackTargetOption = worldState.getOrDefault(GOAPSensors.NEAREST_ATTACKABLE_TARGET.key(), Option.none());

            return attackTargetOption.isSomeAnd(attackTarget -> marine.distanceToSqr(attackTarget) <= CHARGE_DISTANCE_SQR);
        }
    );

    /**
     * The condition the withdrawal is trying to reach, and so what ends it. True with no target, so a retreat whose
     * attacker dies simply completes.
     */
    public static final Sensor.Mono<Marine, Boolean> IS_AT_SAFE_DISTANCE = Sensors.lazyCompose(
        StateKey.sensed("is_at_safe_distance"),
        (marine, worldState) -> {
            var attackTargetOption = worldState.getOrDefault(GOAPSensors.NEAREST_ATTACKABLE_TARGET.key(), Option.none());

            if (attackTargetOption.isNone()) {
                return true;
            }

            return marine.distanceToSqr((LivingEntity) attackTargetOption.unwrap()) >= SAFE_DISTANCE_SQR;
        }
    );

    /**
     * The nearest attack target is a tough enemy: fought for two seconds and still not dropping. See
     * {@link MarineEngagement}.
     */
    public static final Sensor.Mono<Marine, Boolean> IS_ATTACK_TARGET_TOUGH = Sensors.lazyCompose(
        StateKey.sensed("is_attack_target_tough"),
        (marine, worldState) -> {
            var attackTargetOption = worldState.getOrDefault(GOAPSensors.NEAREST_ATTACKABLE_TARGET.key(), Option.none());

            return attackTargetOption.isSomeAnd(
                attackTarget -> attackTarget instanceof LivingEntity living && MarineEngagement.isTough(marine, living)
            );
        }
    );

    /**
     * A reason to give ground: low on ammunition or fighting a tough enemy. The marine keeps firing while it backs off.
     */
    public static final Sensor.Mono<Marine, Boolean> SHOULD_WITHDRAW = Sensors.lazyCompose(
        StateKey.sensed("should_withdraw"),
        (marine, worldState) -> worldState.getOrDefault(IS_LOW_ON_AMMUNITION.key(), false)
            || worldState.getOrDefault(IS_ATTACK_TARGET_TOUGH.key(), false)
    );

    /**
     * Whether a withdrawal is under way. Stays true for the whole retreat; other behaviours should test this, not
     * {@link #SHOULD_FALL_BACK}, which goes false once the marine is out of charge distance.
     */
    public static final Sensor.Mono<Marine, Boolean> IS_FALLING_BACK = Sensors.lazyCompose(
        StateKey.sensed("is_falling_back"),
        (marine, worldState) -> worldState.getOrDefault(SHOULD_WITHDRAW.key(), false)
            && worldState.getOrDefault(GOAPSensors.HAS_ATTACK_TARGET.key(), false)
            && !worldState.getOrDefault(IS_AT_SAFE_DISTANCE.key(), false)
    );

    /**
     * Planning gate for the whole behaviour: a withdrawal is under way and the target is close enough to be charging.
     */
    public static final Sensor.Mono<Marine, Boolean> SHOULD_FALL_BACK = Sensors.lazyCompose(
        StateKey.sensed("should_fall_back"),
        (marine, worldState) -> worldState.getOrDefault(IS_FALLING_BACK.key(), false)
            && worldState.getOrDefault(IS_ATTACK_TARGET_CHARGING.key(), false)
    );

    private FallBackSensors() {
        throw new UnsupportedOperationException();
    }
}
