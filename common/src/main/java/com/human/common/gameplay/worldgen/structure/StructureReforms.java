package com.human.common.gameplay.worldgen.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dec 7 - multiblocks a structure placed turned, re-formed once every block of them is in the world. [stated] "fix that
 * tank rotation issue because cryotanks and such can be larger fluid tanks aquariums basically any multiblock".
 * <p>
 * A turned multiblock has its master or controller on a corner the layout does not expect, and its blocks' shape states
 * stamped for the old direction. The fix is the same re-form a ship landing turned gets - but a structure is placed
 * during world generation, a piece at a time and chunk by chunk, so the re-form waits until the multiblock's block
 * entity is in a live world AND every chunk it can reach is loaded.
 * </p>
 * <p>
 * The block entity carries a saved "re-form pending" flag, so nothing is lost to a restart or an unload: it queues
 * itself here each time it joins a live world ({@code setLevel}) and clears the flag when re-formed. The queue holds
 * positions only and is looked at once a second, and only when it is not empty - no cost at all otherwise.
 * </p>
 */
public final class StructureReforms {

    /**
     * A multiblock block entity that can be re-formed after a turned structure placed it - or after anything else
     * turned or moved it (WorldEdit, another mod), which it finds out by checking itself when it joins a live world.
     */
    public interface Reformable {

        boolean structureReformPending();

        /**
         * Whether this block checks, once it joins a live world, that its multiblock is still formed right. Only a
         * block whose multiblock could be wrong (a master of more than one block, a link from an older save) - so a
         * base full of tanks costs one look each at load and nothing after.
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
