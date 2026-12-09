package com.human.common.gameplay.radiation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.Set;

/**
 * Where players have placed autunite ore or trinitite, so the radioactiveItems game rule can silence those and leave
 * natural ones alone. Uranium and autunite blocks never generate, so they are always player-placed and never recorded
 * (see RadiatedBlock). Like avp_alien's PlayerPlacedResinData: per dimension, recorded on placement, forgotten on
 * removal, saved with the level and capped.
 */
public class PlayerPlacedRadioactiveData extends SavedData {

    private static final String DATA_NAME = "avp_human_player_placed_radioactive";

    private static final String NBT_POSITIONS = "positions";

    /** A hard ceiling so a world paved in trinitite cannot grow this without bound. */
    private static final int MAX_POSITIONS = 500_000;

    private final Set<Long> positions = new HashSet<>();

    private PlayerPlacedRadioactiveData() {}

    public void record(BlockPos pos) {
        if (positions.size() >= MAX_POSITIONS) {
            return;
        }

        if (positions.add(pos.asLong())) {
            setDirty();
        }
    }

    public void forget(BlockPos pos) {
        if (positions.remove(pos.asLong())) {
            setDirty();
        }
    }

    public boolean contains(BlockPos pos) {
        return positions.contains(pos.asLong());
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag compoundTag, @NotNull HolderLookup.Provider provider) {
        compoundTag.putLongArray(NBT_POSITIONS, positions.stream().mapToLong(Long::longValue).toArray());
        return compoundTag;
    }

    public static PlayerPlacedRadioactiveData load(CompoundTag compoundTag, HolderLookup.Provider provider) {
        var data = new PlayerPlacedRadioactiveData();

        for (var packed : compoundTag.getLongArray(NBT_POSITIONS)) {
            data.positions.add(packed);
        }

        return data;
    }

    public static PlayerPlacedRadioactiveData getOrCreate(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(factory(), DATA_NAME);
    }

    private static Factory<PlayerPlacedRadioactiveData> factory() {
        return new Factory<>(PlayerPlacedRadioactiveData::new, PlayerPlacedRadioactiveData::load, null);
    }
}
