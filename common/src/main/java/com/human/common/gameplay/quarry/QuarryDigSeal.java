package com.human.common.gameplay.quarry;

import com.human.common.registry.init.HumanQuarry;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps liquid out of the chunk a quarry is digging. When a chunk finishes, its containment comes down and water can
 * pour toward the next dug chunk, which had no fields there. So any liquid spreading into the registered dig volume
 * (MixinFlowingFluid_QuarryDigSeal) is refused and the cell becomes a containment field that comes down with the
 * chunk's others. Not registered for ocean or river chunks with drain liquids off, where the sea flows down the hole.
 */
public final class QuarryDigSeal {

    private record Active(
        ResourceKey<Level> dimension,
        int minX,
        int minZ,
        int minY,
        int maxY
    ) {

        boolean contains(BlockPos pos) {
            return pos.getX() >= minX && pos.getX() < minX + 16
                && pos.getZ() >= minZ && pos.getZ() < minZ + 16
                && pos.getY() >= minY && pos.getY() <= maxY;
        }
    }

    /** Weak keys: a quarry that unloads or is broken is dropped, never kept alive by this map. */
    private static final Map<QuarryMiner, Active> ACTIVE = new WeakHashMap<>();

    private QuarryDigSeal() {
        throw new UnsupportedOperationException();
    }

    /** The quarry is digging this chunk, from {@code minY} up to {@code maxY}. */
    static void set(QuarryMiner miner, ServerLevel level, ChunkPos chunk, int minY, int maxY) {
        var active = new Active(level.dimension(), chunk.getMinBlockX(), chunk.getMinBlockZ(), minY, maxY);

        if (!active.equals(ACTIVE.get(miner))) {
            ACTIVE.put(miner, active);
        }
    }

    /** The quarry is not digging (moving on, finished, retracted, broken, or a pass-through water chunk). */
    static void clear(QuarryMiner miner) {
        ACTIVE.remove(miner);
    }

    /** Server stop: nothing is digging, and the next world must not inherit a seal. */
    public static void clearAll() {
        ACTIVE.clear();
    }

    /**
     * Called as a liquid is about to spread into {@code pos}. {@return true if the spread must be refused}: the cell is
     * in a chunk being dug, and is sealed with a containment field if nothing solid is there. Server side; one map
     * check when no quarry is digging.
     */
    public static boolean refuseSpread(LevelAccessor accessor, BlockPos pos) {
        if (ACTIVE.isEmpty() || !(accessor instanceof ServerLevel level)) {
            return false;
        }

        for (var entry : ACTIVE.entrySet()) {
            var active = entry.getValue();

            if (active.dimension() != level.dimension() || !active.contains(pos)) {
                continue;
            }

            var state = level.getBlockState(pos);

            // Air or flowing liquid is replaced by the field; a solid block is left, as the refused spread keeps the
            // liquid out.
            if (state.isAir() || state.canBeReplaced()) {
                level.setBlock(
                    pos,
                    HumanQuarry.QUARRY_CONTAINMENT_FIELD.get().defaultBlockState(),
                    Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE
                );
                entry.getKey().registerField(pos.immutable());
            }

            return true;
        }

        return false;
    }
}
