package com.human.common.gameplay.entity.living.human.marine.ai.equip_armor.sensor;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.human.common.gameplay.entity.ai.goap.HumanGOAPSensors;
import com.human.common.gameplay.entity.living.human.ai.model.ArmorSetTarget;
import com.human.common.gameplay.entity.living.human.ai.model.ItemTarget;
import com.human.common.gameplay.entity.living.human.marine.ai.equip_armor.EquipArmorSensors;
import com.human.common.gameplay.entity.living.human.marine.ai.equip_armor.strategy.ArmorStrategyResult;
import com.just.ai.goap.state.ReadableWorldState;
import com.just.core.functional.option.Option;
import net.minecraft.world.entity.LivingEntity;

public class BestArmorSetTargetSensor {

    public static ArmorSetTarget sense(LivingEntity livingEntity, ReadableWorldState worldState) {
        if (
            worldState.getOrDefault(GOAPSensors.IS_IN_LAVA.key(), false)
                && !worldState.getOrDefault(GOAPSensors.HAS_FIRE_RESISTANCE.key(), false)
        ) {
            return getFullSetFireResistantArmor(worldState);
        }

        if (worldState.getOrDefault(HumanGOAPSensors.IS_NEAR_RADIOACTIVE_BIOME.key(), false)) {
            return worldState.getOrDefault(EquipArmorSensors.MK50_ARMOR_SET_TARGET.key(), ArmorSetTarget.EMPTY);
        }

        if (
            worldState.getOrDefault(GOAPSensors.IS_ON_FIRE.key(), false)
                && !worldState.getOrDefault(GOAPSensors.HAS_FIRE_RESISTANCE.key(), false)
        ) {
            return getFullSetFireResistantArmor(worldState);
        }

        // Dress for a dive when the marine is underwater without water breathing, or the leader it mirrors has
        // committed to staying under (see HumanWaterMovement).
        var isUnderwaterUnaided = worldState.getOrDefault(GOAPSensors.IS_UNDERWATER.key(), false)
            && !worldState.getOrDefault(GOAPSensors.HAS_WATER_BREATHING.key(), false);
        var isLeaderStayingUnderwater = worldState.getOrDefault(HumanGOAPSensors.IS_LEADER_STAYING_UNDERWATER.key(), false);

        // Pressure suit gives air only; the MK50 gives air and environmental protection but is slower. Extreme heat or
        // cold is MK50 or nothing; airless alone is the same choice as a dive.
        var isInExtremeTemperature = worldState.getOrDefault(HumanGOAPSensors.IS_IN_EXTREME_HEAT.key(), false)
            || worldState.getOrDefault(HumanGOAPSensors.IS_IN_EXTREME_COLD.key(), false);

        if (isInExtremeTemperature) {
            var mk50 = worldState.getOrDefault(EquipArmorSensors.MK50_ARMOR_SET_TARGET.key(), ArmorSetTarget.EMPTY);

            if (!mk50.isEmpty()) {
                return mk50;
            }
        }

        var isInAirlessEnvironment = worldState.getOrDefault(HumanGOAPSensors.IS_IN_AIRLESS_ENVIRONMENT.key(), false);

        if (isUnderwaterUnaided || isLeaderStayingUnderwater || isInAirlessEnvironment) {
            var diveSuit = getDiveSuit(worldState);

            // No suit at all: fall through to the normal choice, or the marine would wear nothing in water or vacuum.
            if (!diveSuit.isEmpty()) {
                return diveSuit;
            }
        }

        // TODO: Pick "best" pieces by defense and enchantments, and situational gear: facehugger-resistant helmets,
        //  slow-falling, sneak-speed or leather boots (powdered snow), fire protection when burning, blast protection
        //  near imminent explosions.
        var helmetWorldOption = worldState.getOrDefault(EquipArmorSensors.BEST_HELMET.key(), Option.none());
        var chestplateOption = worldState.getOrDefault(EquipArmorSensors.BEST_CHESTPLATE.key(), Option.none());
        var leggingsOption = worldState.getOrDefault(EquipArmorSensors.BEST_LEGGINGS.key(), Option.none());
        var bootsOption = worldState.getOrDefault(EquipArmorSensors.BEST_BOOTS.key(), Option.none());

        return new ArmorSetTarget(
            helmetWorldOption.<ItemTarget>map(ArmorStrategyResult::itemTarget)
                .unwrapOr(ItemTarget.None.INSTANCE),
            chestplateOption.<ItemTarget>map(ArmorStrategyResult::itemTarget)
                .unwrapOr(ItemTarget.None.INSTANCE),
            leggingsOption.<ItemTarget>map(ArmorStrategyResult::itemTarget)
                .unwrapOr(ItemTarget.None.INSTANCE),
            bootsOption.<ItemTarget>map(ArmorStrategyResult::itemTarget)
                .unwrapOr(ItemTarget.None.INSTANCE)
        );
    }

    /**
     * The pressure suit is the default dive dress (air only, no slowdown). An MK50 already worn is kept: it breathes
     * just as well, and swapping a full set underwater gains nothing.
     */
    private static ArmorSetTarget getDiveSuit(ReadableWorldState worldState) {
        var mk50 = worldState.getOrDefault(EquipArmorSensors.MK50_ARMOR_SET_TARGET.key(), ArmorSetTarget.EMPTY);

        if (!mk50.isEmpty() && mk50.allMatch(ItemTarget.Location.EQUIPPED)) {
            return mk50;
        }

        var pressureSuit = worldState.getOrDefault(EquipArmorSensors.PRESSURE_SUIT_ARMOR_SET_TARGET.key(), ArmorSetTarget.EMPTY);

        return pressureSuit.isEmpty() ? mk50 : pressureSuit;
    }

    private static ArmorSetTarget getFullSetFireResistantArmor(ReadableWorldState worldState) {
        var platedChitinArmorSetTarget = worldState.getOrNull(EquipArmorSensors.PLATED_NETHER_CHITIN_ARMOR_SET_TARGET.key());

        if (platedChitinArmorSetTarget != null && !platedChitinArmorSetTarget.isEmpty()) {
            return platedChitinArmorSetTarget;
        }

        return worldState.getOrDefault(EquipArmorSensors.NETHER_CHITIN_ARMOR_SET_TARGET.key(), ArmorSetTarget.EMPTY);
    }
}
