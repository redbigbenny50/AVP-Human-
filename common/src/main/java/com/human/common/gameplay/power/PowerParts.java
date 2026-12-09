package com.human.common.gameplay.power;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Cables into a machine bigger than one block, such as the genetic machines, which take power through any bottom block.
 * Only the core holds a power block entity, so a face of a non-core part can lead straight to the core: a cable there
 * links to the core as if it touched it. Parts never join a grid themselves. Used by
 * {@code PowerGridExploreUtil.discover}, {@code PowerGridManager} and {@code CableBlock}.
 */
public final class PowerParts {

    /** A block, some of whose non-core parts take a cable for the core. */
    public interface PartBlock {

        /**
         * The core this block's {@code face} feeds, when {@code pos} is a NON-core part of this machine and that face
         * takes a cable. Null for the core itself (its own faces are its block entity's business), and for every face
         * that takes no cable.
         */
        @Nullable
        BlockPos coreThrough(BlockGetter level, BlockPos pos, BlockState state, Direction face);

        /**
         * Every (part position, face) of the machine whose core is at {@code core} that takes a cable. Called from the
         * core's side of a walk, so the walk can step out of the machine to those cables.
         */
        void cableFaces(BlockPos core, BlockState coreState, BiConsumer<BlockPos, Direction> sink);
    }

    private PowerParts() {}

    /**
     * The core a cable at {@code pos.relative(face)} would reach through the block at {@code pos}, or null. Checked
     * against the world: the core must really be there, loaded, holding a power block entity.
     */
    public static @Nullable BlockPos coreThrough(Level level, BlockPos pos, Direction face) {
        if (!level.isLoaded(pos)) {
            return null;
        }

        var state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof PartBlock part)) {
            return null;
        }

        var core = part.coreThrough(level, pos, state, face);

        if (core == null || !level.isLoaded(core) || !(level.getBlockEntity(core) instanceof PowerNode)) {
            return null;
        }

        return core;
    }

    /** Same question for the client, which only needs to know whether to draw the cable's arm. */
    public static boolean takesCable(BlockGetter level, BlockPos pos, Direction face) {
        var state = level.getBlockState(pos);
        return state.getBlock() instanceof PartBlock part && part.coreThrough(level, pos, state, face) != null;
    }

    /**
     * The cable positions just outside the machine whose core is at {@code core}, each reached through one of its
     * parts. Positions in unloaded chunks are passed to {@code unloaded} instead, so a walk can retry them when they
     * load.
     */
    public static void cableLinks(Level level, BlockPos core, Consumer<BlockPos> loaded, Consumer<BlockPos> unloaded) {
        var coreState = level.getBlockState(core);

        if (!(coreState.getBlock() instanceof PartBlock machine)) {
            return;
        }

        machine.cableFaces(core, coreState, (partPos, face) -> {
            if (!level.isLoaded(partPos)) {
                unloaded.accept(partPos.immutable());
                return;
            }

            // The part must really be this machine's, and still take a cable on that face.
            if (!core.equals(coreThrough(level, partPos, face))) {
                return;
            }

            var outside = partPos.relative(face);

            if (level.isLoaded(outside)) {
                loaded.accept(outside);
            } else {
                unloaded.accept(outside.immutable());
            }
        });
    }
}
