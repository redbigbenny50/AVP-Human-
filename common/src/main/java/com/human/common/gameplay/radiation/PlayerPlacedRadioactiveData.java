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
 * Nov 4 - WHERE PLAYERS HAVE PLACED AUTUNITE ORE OR TRINITITE, so the radioactiveItems game rule can silence those and
 * leave the natural ones alone. [stated] "make placed radioactive blocks also not give off radiation with the rule ...
 * only player-placed blocks stop (natural ore and nuke trinitite still radiate)."
 * <p>
 * Only these two need remembering: they also occur naturally (ore in geodes, trinitite from a nuke). Uranium and
 * autunite BLOCKS never generate and no nuke makes them, so every one is player-placed by definition and is never
 * recorded here (see RadiatedBlock) - which also covers ones placed before this existed.
 * </p>
 * Same pattern as avp_alien's PlayerPlacedResinData: per dimension, recorded on placement, forgotten the moment the
 * block is removed, saved with the level, capped so it cannot grow without bound.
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
