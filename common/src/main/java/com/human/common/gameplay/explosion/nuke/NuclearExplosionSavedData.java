package com.human.common.gameplay.explosion.nuke;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The carving progress of every unfinished nuclear explosion, per dimension. Otherwise an in-flight explosion lives
 * only in memory, and any world unload (logging out in single-player) leaves a half-dug crater. Restarting is not an
 * option: the terrain transform reads the block it replaces, so a second pass changes the crater. Only resuming works.
 * <p>
 * The stored state is tiny (id, centre, two ints, the opaque cursor array); callbacks are lambdas, so the consumer
 * rebuilds the explosion and then restores the cursor state into it.
 */
public class NuclearExplosionSavedData extends SavedData {

    private static final String FILE_ID = "avp_human_nuclear_explosions";

    private static final String NBT_EXPLOSIONS = "Explosions";

    private static final String NBT_ID = "Id";

    private static final String NBT_CENTER_X = "CenterX";

    private static final String NBT_CENTER_Y = "CenterY";

    private static final String NBT_CENTER_Z = "CenterZ";

    private static final String NBT_RADIUS = "Radius";

    private static final String NBT_MAX_KNOCKBACK = "MaxKnockback";

    private static final String NBT_CURSOR_STATE = "CursorState";

    private static final String NBT_DRAINS = "Drains";

    /** A crater still being drained of water; restarted from the start on load (draining twice changes nothing). */
    public record PendingDrain(
        UUID id,
        net.minecraft.core.BlockPos center,
        int radius,
        int depth
    ) {}

    /**
     * Everything needed to rebuild an interrupted explosion and put it back where it stopped.
     *
     * @param cursorState opaque to this class - produced by and only meaningful to the explosion library.
     */
    public record PendingExplosion(
        UUID id,
        Vec3 center,
        int radius,
        int maxKnockback,
        int[] cursorState
    ) {}

    /**
     * The three-argument factory on purpose: the two-argument one is a NeoForge patch that passes a null data-fix type,
     * which crashes on unpatched vanilla (Fabric). Which type is named barely matters, since the file is stamped with
     * the current data version and never needs fixing.
     */
    public static NuclearExplosionSavedData get(ServerLevel level) {
        return level.getDataStorage()
            .computeIfAbsent(
                new SavedData.Factory<>(
                    NuclearExplosionSavedData::new,
                    NuclearExplosionSavedData::load,
                    null
                ),
                FILE_ID
            );
    }

    public static NuclearExplosionSavedData load(CompoundTag compoundTag, HolderLookup.Provider registries) {
        var savedData = new NuclearExplosionSavedData();
        var listTag = compoundTag.getList(NBT_EXPLOSIONS, Tag.TAG_COMPOUND);

        for (var i = 0; i < listTag.size(); i++) {
            var entry = listTag.getCompound(i);

            if (!entry.hasUUID(NBT_ID)) {
                continue;
            }

            var id = entry.getUUID(NBT_ID);
            var center = new Vec3(
                entry.getDouble(NBT_CENTER_X),
                entry.getDouble(NBT_CENTER_Y),
                entry.getDouble(NBT_CENTER_Z)
            );

            savedData.pendingExplosions.put(
                id,
                new PendingExplosion(
                    id,
                    center,
                    entry.getInt(NBT_RADIUS),
                    entry.getInt(NBT_MAX_KNOCKBACK),
                    entry.getIntArray(NBT_CURSOR_STATE)
                )
            );
        }

        var drainTags = compoundTag.getList(NBT_DRAINS, Tag.TAG_COMPOUND);

        for (var i = 0; i < drainTags.size(); i++) {
            var entry = drainTags.getCompound(i);

            if (!entry.hasUUID(NBT_ID)) {
                continue;
            }

            var id = entry.getUUID(NBT_ID);
            savedData.pendingDrains.put(
                id,
                new PendingDrain(
                    id,
                    new net.minecraft.core.BlockPos(entry.getInt(NBT_CENTER_X), entry.getInt(NBT_CENTER_Y), entry.getInt(NBT_CENTER_Z)),
                    entry.getInt(NBT_RADIUS),
                    entry.getInt("Depth")
                )
            );
        }

        return savedData;
    }

    private final Map<UUID, PendingExplosion> pendingExplosions = new LinkedHashMap<>();

    private final Map<UUID, PendingDrain> pendingDrains = new LinkedHashMap<>();

    public void recordDrain(UUID id, net.minecraft.core.BlockPos center, int radius, int depth) {
        pendingDrains.put(id, new PendingDrain(id, center.immutable(), radius, depth));
        setDirty();
    }

    public void forgetDrain(UUID id) {
        if (pendingDrains.remove(id) != null) {
            setDirty();
        }
    }

    public List<PendingDrain> pendingDrains() {
        return List.copyOf(pendingDrains.values());
    }

    /**
     * Records the progress of an explosion, overwriting any earlier snapshot of the same one. Called once per carving
     * cycle; it only sets a dirty flag, so at most one cycle of progress can be lost.
     */
    public void record(UUID id, Vec3 center, int radius, int maxKnockback, int[] cursorState) {
        pendingExplosions.put(id, new PendingExplosion(id, center, radius, maxKnockback, cursorState));
        setDirty();
    }

    public void forget(UUID id) {
        if (pendingExplosions.remove(id) != null) {
            setDirty();
        }
    }

    /** A snapshot of what is outstanding, safe to iterate while resuming (which re-records into this map). */
    public List<PendingExplosion> pendingExplosions() {
        return List.copyOf(pendingExplosions.values());
    }

    @Override
    public @NotNull CompoundTag save(@NotNull CompoundTag compoundTag, @NotNull HolderLookup.Provider registries) {
        var listTag = new ListTag();

        for (var pendingExplosion : pendingExplosions.values()) {
            var entry = new CompoundTag();

            entry.putUUID(NBT_ID, pendingExplosion.id());
            entry.putDouble(NBT_CENTER_X, pendingExplosion.center().x());
            entry.putDouble(NBT_CENTER_Y, pendingExplosion.center().y());
            entry.putDouble(NBT_CENTER_Z, pendingExplosion.center().z());
            entry.putInt(NBT_RADIUS, pendingExplosion.radius());
            entry.putInt(NBT_MAX_KNOCKBACK, pendingExplosion.maxKnockback());
            entry.putIntArray(NBT_CURSOR_STATE, pendingExplosion.cursorState());

            listTag.add(entry);
        }

        compoundTag.put(NBT_EXPLOSIONS, listTag);

        var drainTags = new ListTag();

        for (var drain : pendingDrains.values()) {
            var entry = new CompoundTag();

            entry.putUUID(NBT_ID, drain.id());
            entry.putInt(NBT_CENTER_X, drain.center().getX());
            entry.putInt(NBT_CENTER_Y, drain.center().getY());
            entry.putInt(NBT_CENTER_Z, drain.center().getZ());
            entry.putInt(NBT_RADIUS, drain.radius());
            entry.putInt("Depth", drain.depth());

            drainTags.add(entry);
        }

        if (!drainTags.isEmpty()) {
            compoundTag.put(NBT_DRAINS, drainTags);
        }

        return compoundTag;
    }
}
