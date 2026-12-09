package com.human.common.gameplay.level.patrol;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.level.patrol.decorator.MarineDecorator;
import com.human.common.gameplay.level.patrol.decorator.squad.MarineSquadLeadershipDecorator;
import com.human.common.gameplay.level.patrol.impl.MarineSpawner;
import com.human.common.gameplay.level.patrol.impl.WolfSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.BiPredicate;
import java.util.function.Supplier;

/**
 * One kind of soldier patrol: which unit, where it spawns, how often, and how it is equipped. All patrols are listed in
 * {@link SoldierPatrols}; a new unit's patrol is one more entry there.
 */
public final class SoldierPatrol {

    /** How a patrol's squad is put together once its spot is found. */
    @FunctionalInterface
    public interface Squad {

        void spawn(Level level, Player player, BlockPos.MutableBlockPos position);
    }

    private final String id;

    private final PatrolSpawner spawner;

    private final PatrolSpawnerTicker ticker;

    /**
     * @param id            the save key for its countdown and the name used by /spawnpatrol (keep it stable)
     * @param biomes        where it spawns
     * @param alsoAllowedAt another place it may spawn outside those biomes, or null
     * @param timing        how often
     * @param squad         how its soldiers are spawned and equipped
     */
    public SoldierPatrol(
        String id,
        TagKey<Biome> biomes,
        @Nullable BiPredicate<ServerLevel, BlockPos> alsoAllowedAt,
        PatrolSpawnerTicker.Timing timing,
        Squad squad
    ) {
        this.id = id;
        this.spawner = PatrolSpawner.builder()
            .withCondition(level -> level.getGameRules().getBoolean(GameRules.RULE_DO_PATROL_SPAWNING))
            .withSpawnPositionSelector(player -> {
                var position = PatrolSpawner.PositionSelector.NEAR_PLAYER.select(player);

                if (position == null) {
                    return null;
                }

                if (player.level().getBiome(position).is(biomes)) {
                    return position;
                }

                if (
                    alsoAllowedAt != null
                        && player.level() instanceof ServerLevel serverLevel
                        && alsoAllowedAt.test(serverLevel, position)
                ) {
                    return position;
                }

                return null;
            })
            .build(squad::spawn);
        this.ticker = PatrolSpawnerTicker.builder()
            .withPlayerSelector(PatrolSpawnerTicker.PlayerSelector.RANDOM_NON_SPECTATOR)
            .withTiming(timing)
            .withId(id)
            .build(spawner);
    }

    /**
     * The plain squad most units use: one unit type, a squad leader, everyone in the unit's kit, and (if asked) the
     * tactical marines' dogs.
     */
    public static Squad squadOf(Supplier<EntityType<Marine>> type, MarineDecorator kit, boolean bringsDogs) {
        return (level, player, position) -> {
            List<Marine> soldiers = MarineSpawner.spawn(level, player, position, type.get());

            MarineSquadLeadershipDecorator.INSTANCE.decorate(level, soldiers);

            for (var soldier : soldiers) {
                kit.decorate(level, soldier);
            }

            if (bringsDogs) {
                WolfSpawner.spawnForTacticalMarines(level, soldiers);
            }
        };
    }

    public String id() {
        return id;
    }

    public PatrolSpawner spawner() {
        return spawner;
    }

    public void tick(ServerLevel level) {
        ticker.tick(level);
    }
}
