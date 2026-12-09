package com.human.common.gameplay.entity.living.human.marine;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import java.util.HashSet;
import java.util.Set;

/**
 * Dimensions where a water bucket is no use for fighting fire. Ultra-warm dimensions are known up front; others are
 * learned when a marine pours at its feet and no water appears or it is still burning two seconds later. Shared by all
 * marines on the server; not saved, so a restart lets them check again.
 */
public final class MarineBucketMemory {

    private static final Set<ResourceKey<Level>> WATERLESS = new HashSet<>();

    /**
     * Pre-merge review - the server the memory belongs to. In single player, leaving one world and opening another
     * keeps the same game running, so without this a dimension learned waterless in one world stayed waterless in the
     * next. Weak, so it never keeps a closed world in memory.
     */
    private static java.lang.ref.WeakReference<net.minecraft.server.MinecraftServer> owner = new java.lang.ref.WeakReference<>(null);

    private MarineBucketMemory() {
        throw new UnsupportedOperationException();
    }

    /**
     * Whether a marine should not bother with a bucket here.
     *
     * @param level the level
     * @return true when water is known not to work there
     */
    public static boolean isWaterless(Level level) {
        forgetIfNewWorld(level);
        return level.dimensionType().ultraWarm() || WATERLESS.contains(level.dimension());
    }

    /**
     * Remember that water did not work in {@code level}'s dimension.
     *
     * @param level the level
     */
    public static void markWaterless(Level level) {
        forgetIfNewWorld(level);
        WATERLESS.add(level.dimension());
    }

    private static void forgetIfNewWorld(Level level) {
        var server = level.getServer();

        if (server != null && owner.get() != server) {
            WATERLESS.clear();
            owner = new java.lang.ref.WeakReference<>(server);
        }
    }
}
