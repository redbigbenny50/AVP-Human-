package com.human.common.gameplay.level.patrol;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * Each patrol's countdown to its next spawn, kept with the world. Without it every restart went back to the first
 * delay, so on a server that restarts daily the rarer patrols (up to 7 in-game days) would almost never come.
 */
public final class PatrolTimers extends SavedData {

    private static final String NAME = "avp_human_patrol_timers";

    private final Map<String, Integer> ticksUntilSpawn = new HashMap<>();

    private PatrolTimers() {}

    /** Kept with the overworld. */
    public static PatrolTimers get(MinecraftServer server) {
        return server.overworld()
            .getDataStorage()
            .computeIfAbsent(new SavedData.Factory<>(PatrolTimers::new, PatrolTimers::load, null), NAME);
    }

    /** {@return the saved countdown for this patrol, or -1 when none is saved yet} */
    public int get(String patrolId) {
        return ticksUntilSpawn.getOrDefault(patrolId, -1);
    }

    public void set(String patrolId, int ticks) {
        var previous = ticksUntilSpawn.put(patrolId, ticks);

        if (previous == null || previous != ticks) {
            setDirty();
        }
    }

    private static PatrolTimers load(CompoundTag tag, HolderLookup.Provider registries) {
        var timers = new PatrolTimers();

        for (var key : tag.getAllKeys()) {
            timers.ticksUntilSpawn.put(key, Math.max(0, tag.getInt(key)));
        }

        return timers;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider registries) {
        ticksUntilSpawn.forEach(tag::putInt);
        return tag;
    }
}
