package com.human.common.gameplay.level.patrol;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Function;
import java.util.function.IntSupplier;

public class PatrolSpawnerTicker {

    public static Builder builder() {
        return new Builder();
    }

    private final PlayerSelector playerSelector;

    private final PatrolSpawner patrolSpawner;

    private final Timing timing;

    /** When a spawn roll finds no valid spot (wrong biome, no ground), it tries again after a minute. */
    private static final int RETRY_AFTER_FAILED_ROLL_TICKS = 1200;

    private int ticksUntilSpawn;

    /** The save key for the countdown; null keeps it in memory only. */
    private final String id;

    /** The saved timers the countdown was last read from; a new world's timers are read again. */
    private PatrolTimers loadedFrom;

    private PatrolSpawnerTicker(
        PlayerSelector playerSelector,
        PatrolSpawner patrolSpawner,
        Timing timing,
        String id
    ) {
        this.playerSelector = playerSelector;
        this.patrolSpawner = patrolSpawner;
        this.timing = timing;
        this.id = id;
        this.ticksUntilSpawn = timing.getInitialDelayInTicks();
    }

    public void tick(Level level) {
        var timers = id != null && level instanceof net.minecraft.server.level.ServerLevel serverLevel
            ? PatrolTimers.get(serverLevel.getServer())
            : null;

        // First tick in this world: continue the saved countdown (a new world starts from the first delay).
        if (timers != null && timers != loadedFrom) {
            loadedFrom = timers;
            var saved = timers.get(id);
            this.ticksUntilSpawn = saved >= 0 ? saved : timing.getInitialDelayInTicks();
        }

        this.ticksUntilSpawn = Math.max(ticksUntilSpawn - 1, 0);

        if (ticksUntilSpawn > 0) {
            save(timers);
            return;
        }

        if (!patrolSpawner.canSpawn(level)) {
            return;
        }

        var players = playerSelector.select(level);
        var spawned = false;

        for (var player : players) {
            spawned |= patrolSpawner.spawnFor(player);
        }

        var frequency = timing.getFrequencyInTicks(level);
        this.ticksUntilSpawn = spawned ? frequency : Math.min(frequency, RETRY_AFTER_FAILED_ROLL_TICKS);
        save(timers);
    }

    private void save(PatrolTimers timers) {
        if (timers != null) {
            timers.set(id, ticksUntilSpawn);
        }
    }

    public static class Builder {

        private PlayerSelector playerSelector;

        private Timing timing;

        private String id;

        private Builder() {
            this.playerSelector = PlayerSelector.RANDOM_NON_SPECTATOR;
            this.timing = Timing.EVERY_THREE_TO_SIX_DAYS;
        }

        public Builder withPlayerSelector(PlayerSelector playerSelector) {
            this.playerSelector = playerSelector;
            return this;
        }

        public Builder withTiming(Timing timing) {
            this.timing = timing;
            return this;
        }

        /** Saves the countdown with the world under this key, so a restart carries on from where it was. */
        public Builder withId(String id) {
            this.id = id;
            return this;
        }

        public PatrolSpawnerTicker build(PatrolSpawner patrolSpawner) {
            return new PatrolSpawnerTicker(playerSelector, patrolSpawner, timing, id);
        }
    }

    public interface PlayerSelector {

        PlayerSelector RANDOM_NON_SPECTATOR = PlayerSelector::getRandomNonSpectator;

        List<Player> select(Level level);

        static List<Player> getRandomNonSpectator(Level level) {
            var players = level.players()
                .stream()
                .filter(player -> !player.isSpectator())
                .toList();

            if (players.isEmpty()) {
                return List.of();
            }

            var randomIndex = level.random.nextInt(players.size());

            return List.of(players.get(randomIndex));
        }
    }

    public record Timing(
        IntSupplier initialDelayInTicksSupplier,
        Function<Level, Integer> frequencyInTicksSupplier
    ) {

        public static final int TICKS_PER_DAY = 24_000;

        public static final Timing EVERY_THREE_TO_SIX_DAYS = new Timing(
            () -> TICKS_PER_DAY,
            level -> TICKS_PER_DAY * 3 + level.random.nextInt(TICKS_PER_DAY * 3)
        );

        public int getFrequencyInTicks(Level level) {
            return frequencyInTicksSupplier.apply(level);
        }

        public int getInitialDelayInTicks() {
            return initialDelayInTicksSupplier.getAsInt();
        }
    }
}
