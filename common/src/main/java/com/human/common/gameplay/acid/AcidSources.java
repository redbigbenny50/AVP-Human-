package com.human.common.gameplay.acid;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;

/**
 * How much life each poured acid source has left, per dimension: 20 seconds, then it and everything that flowed from it
 * drain away. A saved map, because a block position gets only one scheduled tick and the acid's 4-tick bite uses it;
 * each bite subtracts from the entry here (double when touching water). Entries go when the source does
 * ({@link AcidLiquidBlock#onRemove}); an unknown source gets a fresh lifetime on its first bite.
 */
public final class AcidSources extends SavedData {

    /** 20 seconds, as long as one bleed's blood (avp_alien Acid.DEFAULT_MAX_LIFE_IN_TICKS). */
    public static final int LIFETIME_TICKS = 20 * 20;

    private static final String NAME = "avp_human_acid_sources";

    private static final String POSITIONS = "positions";

    private static final String REMAINING = "remaining";

    private final Map<Long, Integer> remaining = new HashMap<>();

    private AcidSources() {}

    public static AcidSources get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new SavedData.Factory<>(AcidSources::new, AcidSources::load, null), NAME);
    }

    /** A source was poured here: it gets the full lifetime. */
    public void start(BlockPos pos) {
        remaining.put(pos.asLong(), LIFETIME_TICKS);
        setDirty();
    }

    public void forget(BlockPos pos) {
        if (remaining.remove(pos.asLong()) != null) {
            setDirty();
        }
    }

    /**
     * Ages the source at {@code pos} by {@code ticks}.
     *
     * @return true when it has run out - the entry is gone and the caller removes the source
     */
    public boolean age(BlockPos pos, int ticks) {
        var key = pos.asLong();
        int left = remaining.getOrDefault(key, LIFETIME_TICKS);

        left -= ticks;
        setDirty();

        if (left <= 0) {
            remaining.remove(key);
            return true;
        }

        remaining.put(key, left);
        return false;
    }

    private static AcidSources load(CompoundTag tag, HolderLookup.Provider registries) {
        var sources = new AcidSources();
        var positions = tag.getLongArray(POSITIONS);
        var left = tag.getIntArray(REMAINING);

        for (int i = 0; i < Math.min(positions.length, left.length); i++) {
            sources.remaining.put(positions[i], left[i]);
        }

        return sources;
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        var positions = new long[remaining.size()];
        var left = new int[remaining.size()];
        var index = 0;

        for (var entry : remaining.entrySet()) {
            positions[index] = entry.getKey();
            left[index] = entry.getValue();
            index++;
        }

        tag.put(POSITIONS, new LongArrayTag(positions));
        tag.putIntArray(REMAINING, left);
        return tag;
    }
}
