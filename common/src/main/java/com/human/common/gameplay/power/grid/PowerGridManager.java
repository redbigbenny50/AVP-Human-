package com.human.common.gameplay.power.grid;

import com.human.common.gameplay.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class PowerGridManager {

    private static final Direction[] VALUES = Direction.values();

    private final PowerGridDSU dsu;

    // Root BlockPos -> its PowerGrid.
    private final Map<BlockPos, PowerGrid> grids;

    /** Positions removed since the last tick, rebuilt in one pass. */
    private final Set<BlockPos> pendingSplits;

    /**
     * Positions a discovery walk skipped because their chunk was unloaded. Re-checked periodically; once loaded, the
     * network is re-walked from there and the halves merge.
     */
    private final Set<BlockPos> frontier;

    private int frontierTimer;

    /**
     * Stand-in nodes for other mods' blocks on each cable's six faces (see ExternalPortNodes). Replaced whenever the
     * cable is re-examined, so a merge or rebuild never leaves two.
     */
    private final Map<BlockPos, PowerNode[]> externals = new HashMap<>();

    /**
     * Faces that offer energy to another mod's block our cable cannot push into (flux plugs and points, energy pipes),
     * see ExposedCableFace. Kept beside {@link #externals} and cleared with it.
     */
    private final Map<BlockPos, com.human.common.gameplay.power.external.ExposedCableFace[]> exposed = new HashMap<>();

    /** The face of {@code cable} that offers energy on {@code face}, or null; what the energy capabilities answer. */
    public @org.jetbrains.annotations.Nullable com.human.common.gameplay.power.external.ExposedCableFace exposedFace(
        BlockPos cable,
        Direction face
    ) {
        var faces = exposed.get(cable);
        return faces == null ? null : faces[face.ordinal()];
    }

    /**
     * Cables whose arms and flange colours need another look (every cable a discovery walk passes). Handled after the
     * walk in {@link #tick}, since changing a block mid-walk could merge grids during it.
     */
    private final Set<BlockPos> pendingVisuals = new HashSet<>();

    /**
     * Members whose node left by unloading; the position is still part of the network. Cleared on reload
     * ({@link #registerNode}) or when a broken block's split is rebuilt. Read by {@link #isGridPartlyUnloaded}.
     */
    private final Set<BlockPos> unloadedMembers = new HashSet<>();

    /** {@link #isGridPartlyUnloaded} answers, per grid root, for one tick - many machines on one grid ask once. */
    private final Map<BlockPos, Boolean> partlyUnloadedCache = new HashMap<>();

    private long partlyUnloadedTick = Long.MIN_VALUE;

    public PowerGridManager() {
        this.dsu = new PowerGridDSU();
        this.grids = new HashMap<>();
        this.pendingSplits = new HashSet<>();
        this.frontier = new HashSet<>();
    }

    /** Called once per tick. Pending rebuilds drain first, so power never flows across a known-stale graph. */
    public void tick(Level level) {
        if (!pendingSplits.isEmpty()) {
            rebuildPending(level);
        }

        // Cheap: the frontier holds only the few positions where a walk hit an unloaded chunk, checked every
        // {@value #FRONTIER_INTERVAL_TICKS} ticks, and is usually empty.
        if (!frontier.isEmpty() && ++frontierTimer >= FRONTIER_INTERVAL_TICKS) {
            frontierTimer = 0;
            retryFrontier(level);
        }

        // Drop empty grids: a split leaves behind roots that own nothing.
        grids.values().removeIf(PowerGrid::isEmpty);

        for (var grid : grids.values()) {
            grid.tick();
        }

        if (!pendingVisuals.isEmpty() && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            var cables = new ArrayList<>(pendingVisuals);

            pendingVisuals.clear();

            for (var cable : cables) {
                if (serverLevel.isLoaded(cable)) {
                    com.human.common.gameplay.block.power.CableBlock.refreshVisual(serverLevel, cable);
                }
            }
        }
    }

    private static final int FRONTIER_INTERVAL_TICKS = 40;

    /**
     * Re-links across chunk borders that have since loaded. Nothing in a cable-only chunk ticks, so without this a long
     * cable run to a remote generator would stay split in two for good.
     */
    private void retryFrontier(Level level) {
        var ready = new ArrayList<BlockPos>();

        for (var pos : frontier) {
            if (level.isLoaded(pos)) {
                ready.add(pos);
            }
        }

        if (ready.isEmpty()) {
            return;
        }

        frontier.removeAll(ready);

        for (var pos : ready) {
            if (!PowerGridExploreUtil.isConnectable(level, pos)) {
                // A machine part that just loaded: its core may now reach cables it could not before.
                relinkThroughPart(level, pos);
                continue;
            }

            if (level.getBlockEntity(pos) instanceof PowerNode node) {
                linkOnLoad(level, pos, node);
                continue;
            }

            // A plain cable: link it with no node of its own.
            linkPositions(level, pos, null);
        }
    }

    /**
     * The first node to wake discovers its network once and registers every power block entity found; later nodes on a
     * known position only register themselves (O(1)), avoiding a full walk and union per block on chunk load.
     */
    public void linkOnLoad(Level level, BlockPos pos, PowerNode node) {
        linkPositions(level, pos, node);
    }

    private void linkPositions(Level level, BlockPos pos, PowerNode node) {
        if (dsu.isKnown(pos)) {
            // A known position whose root has no grid sits on a stale chain: its network was split or rebuilt while
            // this
            // part was unloaded. Walking again lets it rejoin the live grid instead of forming a cut-off one of its
            // own.
            if (!grids.containsKey(dsu.find(pos))) {
                linkComponent(level, pos, node);
                return;
            }

            if (node != null) {
                registerNode(pos, node);
            }

            return;
        }

        linkComponent(level, pos, node);
    }

    /**
     * Walks again from a position that may already be on a grid and merges every grid the walk reaches. For multiblock
     * machines ({@link com.human.common.gameplay.power.PowerParts}): the core links before its other blocks exist, so
     * {@link #linkOnLoad} would stop early. Merging folds grids into one root, so nothing is fed twice.
     */
    public void relink(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || !PowerGridExploreUtil.isConnectable(level, pos)) {
            return;
        }

        linkComponent(level, pos, level.getBlockEntity(pos) instanceof PowerNode node ? node : null);
    }

    /** A machine part's chunk loaded or the part changed: walk again from its core. */
    private void relinkThroughPart(Level level, BlockPos partPos) {
        var state = level.getBlockState(partPos);

        if (!(state.getBlock() instanceof com.human.common.gameplay.power.PowerParts.PartBlock part)) {
            return;
        }

        for (var direction : VALUES) {
            var core = part.coreThrough(level, partPos, state, direction);

            if (core != null) {
                relink(level, core);
                return;
            }
        }
    }

    private void linkComponent(Level level, BlockPos pos, PowerNode node) {
        var component = PowerGridExploreUtil.discover(level, pos);

        if (component.isEmpty()) {
            if (node != null) {
                registerNode(pos, node);
            }

            return;
        }

        // Remember where this walk stopped, so a later chunk load can finish the job.
        frontier.addAll(PowerGridExploreUtil.frontierOf(level, component));

        // Chunk-boundary merge: the walk stops at unloaded chunks, so one network can be discovered as several
        // components. Adopt the first existing root found and fold the others into it, nodes and all, rather than
        // re-parenting positions (which would leave a block entity in two grids, fed twice).
        var root = pos;
        var absorbed = new HashSet<BlockPos>();

        for (var member : component) {
            if (dsu.isKnown(member)) {
                var existing = dsu.find(member);

                // Prefer a root that still has a grid over a stale one left by a rebuild.
                if (absorbed.isEmpty() || !grids.containsKey(root) && grids.containsKey(existing)) {
                    root = existing;
                }

                absorbed.add(existing);
            }
        }

        // Only stale roots were found, and the first is not part of this network (often the broken block itself):
        // root the grid here instead, so the removed spot does not come back as a member.
        if (!absorbed.isEmpty() && !grids.containsKey(root) && !component.contains(root)) {
            root = pos;
        }

        var grid = grids.computeIfAbsent(root, r -> new PowerGrid());

        for (var other : absorbed) {
            if (other.equals(root)) {
                continue;
            }

            var merged = grids.remove(other);

            if (merged != null) {
                merged.getProducers().forEach(grid::add);
                merged.getConsumers().forEach(grid::add);
                merged.getStores().forEach(grid::add);
            }

            // A stale root with no grid that is not in this network is left out, so a removed spot isn't re-added.
            if (merged != null || component.contains(other)) {
                dsu.setParent(other, root);
            }
        }

        for (var member : component) {
            dsu.setParent(member, root);

            if (level.getBlockEntity(member) instanceof PowerNode found) {
                grid.add(found);
            }

            attachExternals(level, member, grid);
        }

        // The caller's own block entity may not be reachable via getBlockEntity yet during load.
        dsu.setParent(pos, root);

        if (node != null) {
            grid.add(node);
        }
    }

    /**
     * Queues a removed position for one batched rebuild per tick; an explosion removes many blocks at once and each
     * rebuild walks the network.
     */
    public void queueSplit(BlockPos removedPos) {
        pendingSplits.add(removedPos.immutable());
    }

    private void rebuildPending(Level level) {
        var seeds = new HashSet<BlockPos>();

        for (var removed : pendingSplits) {
            var oldRoot = dsu.find(removed);

            dsu.remove(removed);
            unloadedMembers.remove(removed);
            grids.remove(oldRoot);
            // A removed cable's stand-ins went with its old grid.
            externals.remove(removed);
            exposed.remove(removed);

            for (var direction : VALUES) {
                seeds.add(removed.relative(direction));
            }

            // A removed cable that fed a machine through a part touched that machine's core, which isn't one of its six
            // neighbours. Without this the core keeps a grid that no longer exists.
            PowerGridExploreUtil.coresThroughParts(level, removed, seeds::add);
        }

        pendingSplits.clear();

        var visited = new HashSet<BlockPos>();

        for (var seed : seeds) {
            if (visited.contains(seed) || !PowerGridExploreUtil.isConnectable(level, seed)) {
                continue;
            }

            var component = PowerGridExploreUtil.discover(level, seed);

            if (component.isEmpty()) {
                continue;
            }

            var newRoot = component.iterator().next();
            var grid = new PowerGrid();

            grids.put(newRoot, grid);

            // Where this walk stopped at unloaded chunks, so the far side rejoins when it loads.
            frontier.addAll(PowerGridExploreUtil.frontierOf(level, component));

            for (var pos : component) {
                dsu.setParent(pos, newRoot);
                visited.add(pos);

                if (level.getBlockEntity(pos) instanceof PowerNode node) {
                    grid.add(node);
                }

                attachExternals(level, pos, grid);
            }
        }
    }

    /**
     * Re-examines one cable's faces - a neighbouring block changed, or a face's mode did. A cable not yet on any grid
     * (touching only other mods' blocks) is linked first, which attaches its faces on the way.
     */
    public void refreshCable(Level level, BlockPos pos) {
        if (!(level.getBlockState(pos).getBlock() instanceof com.human.common.gameplay.block.power.CableBlock)) {
            return;
        }

        if (!dsu.isKnown(pos)) {
            linkPositions(level, pos, null);
            return;
        }

        var grid = gridAt(pos);

        if (grid != null) {
            attachExternals(level, pos, grid);
        }
    }

    /**
     * Puts a stand-in node on {@code grid} for each face of this cable touching another mod's energy block, as that
     * face's mode says. Our own blocks join the grid themselves.
     */
    private void attachExternals(Level level, BlockPos pos, PowerGrid grid) {
        var old = externals.remove(pos);

        if (old != null) {
            for (var node : old) {
                if (node != null) {
                    grid.remove(node);
                }
            }
        }

        var oldExposed = exposed.remove(pos);

        if (oldExposed != null) {
            for (var face : oldExposed) {
                if (face != null) {
                    grid.remove(face.inboundNode());
                    grid.remove(face.outboundNode());
                }
            }
        }

        com.human.common.gameplay.power.external.ExposedCableFace[] offered = null;

        if (
            !(level instanceof net.minecraft.server.level.ServerLevel serverLevel)
                || !(level.getBlockState(pos).getBlock() instanceof com.human.common.gameplay.block.power.CableBlock)
        ) {
            return;
        }

        var energy = com.human.common.gameplay.power.external.ExternalEnergy.Holder.get();
        var modes = com.human.common.gameplay.power.external.CablePortModes.get(serverLevel);
        PowerNode[] nodes = null;

        // Only a cable that meets a block (or still shows a flange to clear) needs its look re-checked after the walk.
        var touchesBlock = level.getBlockState(pos).getValue(com.human.common.gameplay.block.power.CableBlock.PORTED);

        for (var direction : VALUES) {
            var target = pos.relative(direction);

            if (!level.isLoaded(target)) {
                continue;
            }

            var targetState = level.getBlockState(target);

            if (!targetState.isAir() && !(targetState.getBlock() instanceof com.human.common.gameplay.block.power.CableBlock)) {
                touchesBlock = true;
            }

            if (
                PowerGridExploreUtil.isConnectable(level, target)
                    || !com.human.common.gameplay.power.external.ExternalEnergy.mayHoldEnergy(level, target)
            ) {
                continue;
            }

            var port = energy.open(serverLevel, target, direction.getOpposite());
            var node = com.human.common.gameplay.power.external.ExternalPortNodes.create(port, modes.get(pos, direction));

            if (node != null) {
                if (nodes == null) {
                    nodes = new PowerNode[VALUES.length];
                }

                nodes[direction.ordinal()] = node;
                grid.add(node);
            } else {
                // A block our cable cannot push into (it pulls by itself): offer this face to it instead, as its mode
                // allows (ExposedCableFace). Never both on one face, so nothing can loop.
                var face = com.human.common.gameplay.power.external.ExposedCableFace.forMode(modes.get(pos, direction));
                if (face != null) {
                    if (offered == null) {
                        offered = new com.human.common.gameplay.power.external.ExposedCableFace[VALUES.length];
                    }
                    offered[direction.ordinal()] = face;
                    grid.add(face.inboundNode());
                    grid.add(face.outboundNode());
                }
            }
        }

        if (nodes != null) {
            externals.put(pos.immutable(), nodes);
        }

        if (offered != null) {
            exposed.put(pos.immutable(), offered);
        }

        if (touchesBlock) {
            pendingVisuals.add(pos.immutable());
        }
    }

    /**
     * Merges the grids of two positions (e.g., when a new cable connects them).
     */
    public void union(BlockPos a, BlockPos b) {
        var rootA = dsu.find(a);
        var rootB = dsu.find(b);

        if (rootA.equals(rootB)) {
            // Roots are the same, nothing to union here.
            return;
        }

        var gridA = grids.computeIfAbsent(rootA, r -> new PowerGrid());
        var gridB = grids.computeIfAbsent(rootB, r -> new PowerGrid());

        gridA.getProducers().forEach(gridB::add);
        gridA.getConsumers().forEach(gridB::add);
        gridA.getStores().forEach(gridB::add);

        // drop old grid.
        grids.remove(rootA);
        // merge.
        dsu.setParent(rootA, rootB);
    }

    /** @deprecated use {@link #queueSplit(BlockPos)}; this rebuilds immediately and does not batch. */
    @Deprecated
    public void splitGrid(Level level, BlockPos removedPos) {
        var oldRoot = dsu.find(removedPos);

        dsu.remove(removedPos);

        // Remove the old PowerGrid (if it exists).
        grids.remove(oldRoot);

        var visited = new HashSet<BlockPos>();

        for (var direction : VALUES) {
            var neighbor = removedPos.relative(direction);

            if (!visited.contains(neighbor) && PowerGridExploreUtil.isConnectable(level, neighbor)) {
                // BFS from this neighbor.
                var component = PowerGridExploreUtil.discover(level, neighbor);

                // Pick new root (e.g., first block).
                var newRoot = component.iterator().next();

                // Create new PowerGrid.
                var grid = new PowerGrid();
                grids.put(newRoot, grid);

                // Union everything into the new root.
                for (var pos : component) {
                    dsu.setParent(pos, newRoot);
                    visited.add(pos);

                    var blockEntity = level.getBlockEntity(pos);

                    if (blockEntity instanceof PowerNode node) {
                        grid.add(node);
                    }
                }
            }
        }
    }

    /**
     * The grid that owns this position, or null if never linked. Answers from the union-find only, never touching the
     * world, so it is cheap enough to ask every second.
     */
    public @org.jetbrains.annotations.Nullable PowerGrid gridAt(BlockPos pos) {
        if (!dsu.isKnown(pos)) {
            return null;
        }

        return grids.get(dsu.find(pos));
    }

    /**
     * Registers a node (block entity) into the grid at the given position.
     */
    public void registerNode(BlockPos pos, PowerNode node) {
        unloadedMembers.remove(pos);

        var root = dsu.find(pos);
        grids.computeIfAbsent(root, r -> new PowerGrid()).add(node);
    }

    /**
     * Removes a node from its grid (e.g., block broken).
     */
    public void unregisterNode(BlockPos pos, PowerNode node) {
        // Called on chunk unload and on block break. A broken block's chunk is still loaded, so the check below ignores
        // it, and its split rebuild takes it out of the set.
        unloadedMembers.add(pos.immutable());

        var root = dsu.find(pos);
        var grid = grids.get(root);

        if (grid != null) {
            grid.remove(node);
        }
    }

    /**
     * Whether the grid owning {@code pos} is partly unloaded, so a machine without power can tell "a source is in an
     * unloaded chunk" (pause) from "the power is gone". True when a member's chunk unloaded or the grid touches its
     * frontier; errs toward true, which for a cryochamber means pausing rather than thawing. Never loads a chunk;
     * cached per grid for the tick.
     */
    public boolean isGridPartlyUnloaded(Level level, BlockPos pos) {
        if (!dsu.isKnown(pos)) {
            return false;
        }

        var tick = level.getGameTime();

        if (tick != partlyUnloadedTick) {
            partlyUnloadedCache.clear();
            partlyUnloadedTick = tick;
        }

        var root = dsu.find(pos);
        var cached = partlyUnloadedCache.get(root);

        if (cached != null) {
            return cached;
        }

        var answer = false;
        var members = unloadedMembers.iterator();

        while (members.hasNext()) {
            var member = members.next();

            // Loaded again but never re-registered (or a broken block awaiting its split): not unloaded - drop it.
            if (level.isLoaded(member)) {
                members.remove();
                continue;
            }

            if (dsu.isKnown(member) && dsu.find(member).equals(root)) {
                answer = true;
                break;
            }
        }

        if (!answer) {
            frontierLoop:
            for (var edge : frontier) {
                if (level.isLoaded(edge)) {
                    continue;
                }

                for (var direction : VALUES) {
                    var inside = edge.relative(direction);

                    if (dsu.isKnown(inside) && dsu.find(inside).equals(root)) {
                        answer = true;
                        break frontierLoop;
                    }
                }
            }
        }

        partlyUnloadedCache.put(root, answer);

        return answer;
    }
}
