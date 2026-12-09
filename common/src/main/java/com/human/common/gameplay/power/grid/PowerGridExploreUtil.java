package com.human.common.gameplay.power.grid;

import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.gameplay.power.PowerParts;
import com.human.common.registry.init.HumanBlocks;
import com.just.core.traversal.BFS;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class PowerGridExploreUtil {

    private static final Direction[] VALUES = Direction.values();

    /**
     * Performs a BFS traversal to find all physically connected cable blocks and power nodes.
     *
     * @param start The position to begin traversal.
     * @return A set of all positions in the same network component.
     */
    public static Set<BlockPos> discover(Level level, BlockPos start) {
        var visited = new HashSet<BlockPos>();

        BFS.traverse(start, current -> neighbours(level, current), visited::add);

        return visited;
    }

    /**
     * What one step of a walk reaches from {@code current}: the six faces, plus the steps through a multi-block
     * machine's parts ({@link PowerParts}).
     */
    private static List<BlockPos> neighbours(Level level, BlockPos current) {
        var out = new ArrayList<BlockPos>(6);

        for (var direction : VALUES) {
            // A face is traversable only when both the block we leave and the block we enter have it open. Checking one
            // end would make a closed port leak one way (power pulled out of a battery from the far side).
            if (!portsOpen(level, current, direction)) {
                continue;
            }

            var next = current.relative(direction);

            if (isConnectable(level, next)) {
                out.add(next);
                continue;
            }

            // A cable against a part of a bigger machine reaches that machine's core.
            var core = PowerParts.coreThrough(level, next, direction.getOpposite());

            if (core != null) {
                out.add(core);
            }
        }

        // ...and the other way: a machine's core reaches out to the cables at its parts.
        PowerParts.cableLinks(level, current, outside -> {
            if (isConnectable(level, outside)) {
                out.add(outside);
            }
        }, ignored -> {});

        return out;
    }

    /**
     * The cores a removed or changed position touched through machine parts - the seeds a rebuild must also start from,
     * because they are not among that position's six neighbours.
     */
    public static void coresThroughParts(Level level, BlockPos pos, java.util.function.Consumer<BlockPos> sink) {
        for (var direction : VALUES) {
            var core = PowerParts.coreThrough(level, pos.relative(direction), direction.getOpposite());

            if (core != null) {
                sink.accept(core);
            }
        }
    }

    /** Determines if a connection exists between two adjacent positions. */
    /**
     * Collects the positions the walk refused because their chunk was not loaded. Without this a grid split by a
     * corridor of plain cable would never re-link: nothing ticks there to trigger discovery when those chunks load.
     */
    public static Set<BlockPos> frontierOf(Level level, Set<BlockPos> component) {
        var frontier = new HashSet<BlockPos>();

        for (var member : component) {
            for (var direction : Direction.values()) {
                var neighbour = member.relative(direction);

                if (!level.isLoaded(neighbour) && !component.contains(neighbour)) {
                    frontier.add(neighbour.immutable());
                }
            }

            // A machine whose parts, or the cables beyond them, sit in a chunk that has not loaded yet.
            if (level.isLoaded(member)) {
                PowerParts.cableLinks(level, member, ignored -> {}, frontier::add);
            }
        }

        return frontier;
    }

    /** True when neither side has closed the face between these two positions. */
    public static boolean portsOpen(Level level, BlockPos from, Direction direction) {
        // The chunk guard applies here too: never read a block entity in an unloaded chunk just to test a port.
        if (!level.isLoaded(from)) {
            return false;
        }

        var to = from.relative(direction);

        // Two power blocks that join each other directly (solar panels side by side) connect whatever their cable faces
        // say - see PowerNodeBlockEntity.joinsNeighbour. Both must agree.
        if (
            level.isLoaded(to)
                && level.getBlockEntity(from) instanceof PowerNodeBlockEntity fromNode
                && level.getBlockEntity(to) instanceof PowerNodeBlockEntity toNode
                && fromNode.joinsNeighbour(direction, toNode)
                && toNode.joinsNeighbour(direction.getOpposite(), fromNode)
        ) {
            return true;
        }

        // Any block that says which faces carry power (PowerFaces), not only PowerNodeBlockEntity: the Create
        // converters cannot extend it and would otherwise connect on every face.
        if (level.getBlockEntity(from) instanceof com.human.common.gameplay.power.PowerFaces node && !node.isFaceConnectable(direction)) {
            return false;
        }

        if (!level.isLoaded(to)) {
            return false;
        }

        return !(level.getBlockEntity(to) instanceof com.human.common.gameplay.power.PowerFaces neighbour)
            || neighbour.isFaceConnectable(direction.getOpposite());
    }

    public static boolean isConnectable(Level level, BlockPos blockPos) {
        // Chunk guard: getBlockState on an unloaded position loads the chunk, so one cable toward unexplored terrain
        // could chain-load chunks. An unloaded neighbour is simply not connected; its own placement re-links it when it
        // loads.
        if (!level.isLoaded(blockPos)) {
            return false;
        }

        var toState = level.getBlockState(blockPos);

        // Check if the destination block is a cable or power node.
        var toBlock = toState.getBlock();

        if (toBlock == HumanBlocks.CABLE.get()) {
            return true;
        }

        return level.getBlockEntity(blockPos) instanceof PowerNode;
    }
}
