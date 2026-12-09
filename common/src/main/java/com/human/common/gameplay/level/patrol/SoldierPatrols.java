package com.human.common.gameplay.level.patrol;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.level.patrol.decorator.gear.ApeGearDecorator;
import com.human.common.gameplay.level.patrol.decorator.gear.MarineGearDecorator;
import com.human.common.gameplay.level.patrol.decorator.gear.TacticalMarineGearDecorator;
import com.human.common.gameplay.level.patrol.decorator.gear.WYCGearDecorator;
import com.human.common.gameplay.level.patrol.decorator.gear.WYEGearDecorator;
import com.human.common.gameplay.level.patrol.decorator.gear.WYSOCGearDecorator;
import com.human.common.gameplay.level.patrol.decorator.gear.WYSOEGearDecorator;
import com.human.common.gameplay.level.patrol.decorator.squad.MarineSquadLeadershipDecorator;
import com.human.common.gameplay.level.patrol.impl.MarineSpawner;
import com.human.common.gameplay.level.patrol.impl.WolfSpawner;
import com.human.common.registry.init.HumanEntityTypes;
import com.human.common.registry.tag.HumanBiomeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Every soldier patrol, in one list. A new unit's patrol (a new faction's squad, say) is one more entry: its id, biome
 * tag, timing and squad. The ids are save keys for the patrol countdowns and the /spawnpatrol names, so they stay.
 */
public final class SoldierPatrols {

    /**
     * Tactical marines are a rare variant mixed into ordinary patrols and the only marines that bring dogs. One patrol
     * in five swaps one of its four soldiers for a tactical marine in camo.
     */
    public static final float TACTICAL_MIX_IN_CHANCE = 0.2F;

    private static final int MARINE_PATROL_SIZE = 4;

    public static final List<SoldierPatrol> ALL = List.of(
        new SoldierPatrol(
            "marine",
            HumanBiomeTags.HAS_MARINE_PATROLS,
            null,
            PatrolSpawnTimings.MARINE_PATROLS,
            SoldierPatrols::marineSquad
        ),
        new SoldierPatrol(
            "tactical_marine",
            HumanBiomeTags.HAS_TACTICAL_MARINE_PATROLS,
            null,
            PatrolSpawnTimings.TACTICAL_MARINE_PATROLS,
            SoldierPatrol.squadOf(HumanEntityTypes.TACTICAL_MARINE, TacticalMarineGearDecorator.INSTANCE, true)
        ),
        // APE units also appear in xenomorph territory outside their usual biomes. Without avp_alien no hive claim
        // exists and that never passes.
        new SoldierPatrol(
            "wy_ape",
            HumanBiomeTags.HAS_WY_APE_PATROLS,
            com.human.common.gameplay.entity.living.human.soldier.HiveTerritory::isHiveTerritory,
            PatrolSpawnTimings.WY_APE_PATROLS,
            SoldierPatrol.squadOf(HumanEntityTypes.WY_APE_TROOPER, ApeGearDecorator.INSTANCE, false)
        ),
        new SoldierPatrol(
            "wy_commando",
            HumanBiomeTags.HAS_WY_COMMANDO_PATROLS,
            null,
            PatrolSpawnTimings.WY_COMMANDO_PATROLS,
            SoldierPatrol.squadOf(HumanEntityTypes.WY_COMMANDO, WYCGearDecorator.INSTANCE, false)
        ),
        new SoldierPatrol(
            "wy_elite",
            HumanBiomeTags.HAS_WY_ELITE_PATROLS,
            null,
            PatrolSpawnTimings.WY_ELITE_PATROLS,
            SoldierPatrol.squadOf(HumanEntityTypes.WY_ELITE, WYEGearDecorator.INSTANCE, false)
        ),
        new SoldierPatrol(
            "wy_spec_ops_commando",
            HumanBiomeTags.HAS_WY_SPEC_OPS_COMMANDO_PATROLS,
            null,
            PatrolSpawnTimings.WY_SPEC_OPS_COMMANDO_PATROLS,
            SoldierPatrol.squadOf(HumanEntityTypes.WY_SPEC_OPS_COMMANDO, WYSOCGearDecorator.INSTANCE, false)
        ),
        new SoldierPatrol(
            "wy_spec_ops_elite",
            HumanBiomeTags.HAS_WY_SPEC_OPS_ELITE_PATROLS,
            null,
            PatrolSpawnTimings.WY_SPEC_OPS_ELITE_PATROLS,
            SoldierPatrol.squadOf(HumanEntityTypes.WY_SPEC_OPS_ELITE, WYSOEGearDecorator.INSTANCE, false)
        )
    );

    private SoldierPatrols() {}

    /** Ticks every patrol's countdown. Overworld only, called once per server tick. */
    public static void tick(ServerLevel level) {
        for (var patrol : ALL) {
            patrol.tick(level);
        }
    }

    public static @Nullable SoldierPatrol byId(String id) {
        for (var patrol : ALL) {
            if (patrol.id().equals(id)) {
                return patrol;
            }
        }

        return null;
    }

    /** Ordinary marines: four soldiers, one in five patrols swapping one for a tactical marine with a dog. */
    private static void marineSquad(
        Level level,
        net.minecraft.world.entity.player.Player player,
        net.minecraft.core.BlockPos.MutableBlockPos position
    ) {
        var withTactical = level.random.nextFloat() < TACTICAL_MIX_IN_CHANCE;
        var regulars = MarineSpawner.spawn(
            level,
            player,
            position,
            HumanEntityTypes.MARINE.get(),
            withTactical ? MARINE_PATROL_SIZE - 1 : MARINE_PATROL_SIZE
        );
        var tacticals = withTactical
            ? MarineSpawner.spawn(level, player, position, HumanEntityTypes.TACTICAL_MARINE.get(), 1)
            : List.<Marine>of();

        var squad = new ArrayList<Marine>(regulars);
        squad.addAll(tacticals);

        MarineSquadLeadershipDecorator.INSTANCE.decorate(level, squad);

        for (var marine : regulars) {
            MarineGearDecorator.INSTANCE.decorate(level, marine);
        }

        for (var marine : tacticals) {
            TacticalMarineGearDecorator.INSTANCE.decorate(level, marine);
        }

        WolfSpawner.spawnForTacticalMarines(level, tacticals);
    }
}
