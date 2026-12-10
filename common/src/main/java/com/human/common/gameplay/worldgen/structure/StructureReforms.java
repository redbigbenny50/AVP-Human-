package com.human.common.gameplay.worldgen.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Re-forms multiblocks a structure placed rotated, once every block is in the world: the master sits on an unexpected
 * corner and shape states face the old way. Structures place chunk by chunk, so the re-form waits until the block
 * entity is in a live world and every chunk it can reach is loaded. A saved "re-form pending" flag survives restarts;
 * the queue is checked once a second, only when not empty.
 */
public final class StructureReforms {

    /**
     * A multiblock block entity that can be re-formed after a turned structure placed it - or after anything else
     * turned or moved it (WorldEdit, another mod), which it finds out by checking itself when it joins a live world.
     */
    public interface Reformable {

        boolean structureReformPending();

        /**
         * Whether this block checks, once in a live world, that its multiblock is still formed right. Only blocks whose
         * multiblock could be wrong, so a base full of tanks costs one look each at load.
         */
        default boolean checkOnJoin() {
            return false;
        }

        /** Whether the multiblock is formed right as the blocks stand. Only asked with every reachable chunk loaded. */
        default boolean formedCorrectly(ServerLevel level) {
            return true;
        }

        /** How far, in blocks, the multiblock can reach from this block - its chunks must all be loaded first. */
        int structureReformReach();

        /** Re-forms the multiblock this block is part of. Clears the flag on every block it re-forms. */
        void structureReform(ServerLevel level);
    }

    private static final int INTERVAL = 20;

    private static final Map<ResourceKey<Level>, Set<Long>> PENDING = new ConcurrentHashMap<>();

    /** Forgets queued checks when the server stops; they are positions in the world that stopped. */
    public static void clear() {
        PENDING.clear();
    }

    private StructureReforms() {}

    /** Queues a block that has just joined a live world or had its data replaced, if it has anything to check. */
    public static void joined(Reformable reformable, Level level, BlockPos pos) {
        if (
            level instanceof ServerLevel serverLevel
                && (reformable.structureReformPending() || reformable.checkOnJoin())
        ) {
            queue(serverLevel, pos);
        }
    }

    public static void queue(ServerLevel level, BlockPos pos) {
        PENDING.computeIfAbsent(level.dimension(), ignored -> ConcurrentHashMap.newKeySet()).add(pos.asLong());
    }

    public static void tick(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || serverLevel.getGameTime() % INTERVAL != 0) {
            return;
        }

        var pending = PENDING.get(serverLevel.dimension());

        if (pending == null || pending.isEmpty()) {
            return;
        }

        for (var iterator = pending.iterator(); iterator.hasNext();) {
            var pos = BlockPos.of(iterator.next());

            // Unloaded: forgotten here, queued again by the block entity when its chunk is back.
            if (!serverLevel.isLoaded(pos)) {
                iterator.remove();
                continue;
            }

            if (
                !(serverLevel.getBlockEntity(pos) instanceof Reformable reformable)
                    || !reformable.structureReformPending() && !reformable.checkOnJoin()
            ) {
                iterator.remove();
                continue;
            }

            var reach = reformable.structureReformReach();

            // Wait for the rest of the multiblock: a neighbouring chunk may still be generating.
            if (!serverLevel.hasChunksAt(pos.offset(-reach, 0, -reach), pos.offset(reach, 0, reach))) {
                continue;
            }

            iterator.remove();

            if (reformable.structureReformPending() || !reformable.formedCorrectly(serverLevel)) {
                reformable.structureReform(serverLevel);
            }
        }
    }
}
