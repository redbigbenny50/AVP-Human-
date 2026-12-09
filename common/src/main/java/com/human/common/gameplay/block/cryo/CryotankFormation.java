package com.human.common.gameplay.block.cryo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Forms cryotanks: a solid box of cryotank blocks on a square base, up to 15x15x15; a single block is a 1x1x1 tank.
 * Any other cluster shape (an L, a hole, a 1x3 footprint) leaves every block its own 1x1x1 tank.
 * <p>
 * Runs on every place and break, never from a tick, and never skips: it loads the chunks it needs (at most 4). Specimens
 * are lifted out and put back into whichever new tank covers their old master if it is free and big enough; only a
 * specimen with nowhere to go is released, awake, at its old tank.
 */
public final class CryotankFormation {

    public static final int MAX_SIZE = 15;

    /** One more than the largest legal tank, so an over-size cluster is noticed instead of walked forever. */
    private static final int MAX_WALK = MAX_SIZE * MAX_SIZE * MAX_SIZE + 1;

    private CryotankFormation() {}

    /** Re-forms the cluster containing {@code start}. Does nothing if {@code start} is not a cryotank. */
    public static void reform(ServerLevel level, BlockPos start) {
        if (!(level.getBlockState(start).getBlock() instanceof CryotankBlock)) {
            return;
        }

        var cluster = walk(level, start);

        record Held(
            BlockPos oldMaster,
            CompoundTag tag,
            float scale,
            float width,
            float height,
            int thaw,
            @org.jetbrains.annotations.Nullable CompoundTag card,
            int priority,
            boolean deactivated
        ) {}

        var held = new ArrayList<Held>();

        for (var pos : cluster) {
            if (level.getBlockEntity(pos) instanceof CryotankBlockEntity tank && tank.isMaster() && tank.hasSpecimen()) {
                held.add(
                    new Held(
                        pos,
                        tank.getSpecimen(),
                        tank.getScale(),
                        tank.specimenWidth(),
                        tank.specimenHeight(),
                        tank.getThawTicks(),
                        tank.getCard(),
                        tank.getPriority(),
                        tank.isDeactivated()
                    )
                );
                // Cleared without a client update: setShape below sends one for every block anyway.
                tank.setSpecimen(null, 1.0F, 0.0F, 0.0F);
            }
        }

        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        for (var pos : cluster) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        int sx = maxX - minX + 1, sy = maxY - minY + 1, sz = maxZ - minZ + 1;
        // The base must be square (1x1 up to 15x15) at any height up to 15; a 1x3 or 2x4 footprint does not form.
        var isBox = cluster.size() < MAX_WALK && sx == sz && sx <= MAX_SIZE && sy <= MAX_SIZE
            && (long) sx * sy * sz == cluster.size();

        var boxMaster = new BlockPos(minX, minY, minZ);

        for (var pos : cluster) {
            var state = level.getBlockState(pos);

            if (state.getBlock() instanceof CryotankBlock block) {
                // The same block in a new state: onRemove/onPlace see their own block and do nothing, the block entity
                // survives, and UPDATE_CLIENTS without neighbour updates keeps this from cascading.
                var look = isBox
                    ? block.shapeState(true, pos.getX() - minX, pos.getY() - minY, pos.getZ() - minZ, sx, sy, sz)
                    : block.shapeState(false, 0, 0, 0, 1, 1, 1);

                if (look != state) {
                    level.setBlock(pos, look, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                }
            }

            if (level.getBlockEntity(pos) instanceof CryotankBlockEntity tank) {
                var changed = isBox ? tank.setShape(boxMaster, sx, sy, sz) : tank.setShape(pos, 1, 1, 1);

                if (changed) {
                    tank.markUpdated();
                }
            }
        }

        for (var specimen : held) {
            var targetPos = isBox ? boxMaster : specimen.oldMaster();
            var placed = false;

            if (level.getBlockEntity(targetPos) instanceof CryotankBlockEntity target && !target.hasSpecimen()) {
                // Measured by the frozen body and pose, like a fresh freeze, not by the stored hitbox.
                var frozen = CryoSpecimens.frozenSize(specimen.tag(), specimen.width(), specimen.height());
                var specimenId = net.minecraft.resources.ResourceLocation.tryParse(specimen.tag().getString("id"));
                var scale = specimenId == null
                    ? CryoSpecimens.fitScale(target, frozen[0], frozen[1])
                    : CryoSpecimens.fitScale(target, specimenId, frozen[0], frozen[1]);

                if (scale > 0.0F) {
                    target.setSpecimen(specimen.tag(), scale, specimen.width(), specimen.height());
                    target.setThawTicks(specimen.thaw());
                    // The sheet, the tube's priority and a deactivation all move with the specimen.
                    target.setCard(specimen.card());
                    target.setPriority(specimen.priority());
                    target.setDeactivated(specimen.deactivated());
                    placed = true;
                }
            }

            if (
                !placed && !CryoSpecimens.releaseNear(
                    level,
                    specimen.tag(),
                    specimen.oldMaster(),
                    1,
                    1,
                    1,
                    specimen.width(),
                    specimen.height(),
                    true
                )
            ) {
                // A release can fail (a UUID clash, a damaged save). The specimen then goes into any free tank in the
                // cluster, fit or not, and is lost only if there is none.
                stash(level, cluster, specimen.tag(), specimen.width(), specimen.height());
            }
        }
    }

    /**
     * Last resort for a specimen that could neither be placed nor released: any empty tank master among {@code where}.
     *
     * @return false only if there was nowhere at all - logged, because it means a specimen was lost
     */
    static boolean stash(ServerLevel level, List<BlockPos> where, CompoundTag tag, float width, float height) {
        for (var pos : where) {
            if (level.getBlockEntity(pos) instanceof CryotankBlockEntity tank && tank.isMaster() && !tank.hasSpecimen()) {
                tank.setSpecimen(tag, 1.0F, width, height);
                return true;
            }
        }

        com.human.Human.LOGGER.error("[Cryo] A specimen could not be placed, released or stashed and was lost: {}", tag.getString("id"));
        return false;
    }

    /**
     * Repairs a tank whose saved positions belong to another place, e.g. one placed or rotated by a structure. Each block
     * holding a specimen but no longer its own master becomes its own master again, so {@link #reform} collects the
     * specimen, then the cluster is re-formed. The controller on the conduits reclaims the tank on its next scan.
     */
    public static void repairStale(ServerLevel level, BlockPos start) {
        if (!(level.getBlockState(start).getBlock() instanceof CryotankBlock)) {
            return;
        }

        for (var pos : walk(level, start)) {
            if (level.getBlockEntity(pos) instanceof CryotankBlockEntity tank && tank.hasStaleMaster()) {
                if (tank.hasSpecimen()) {
                    tank.forgetStaleMaster();
                }
            }
        }

        reform(level, start);
    }

    /** Re-forms every distinct cluster touching {@code pos} - used after a block is broken out of a tank. */
    public static void reformAround(ServerLevel level, BlockPos pos) {
        Set<BlockPos> done = new HashSet<>();

        for (var direction : Direction.values()) {
            var neighbour = pos.relative(direction);

            if (done.contains(neighbour) || !(level.getBlockState(neighbour).getBlock() instanceof CryotankBlock)) {
                continue;
            }

            done.addAll(walk(level, neighbour));
            reform(level, neighbour);
        }
    }

    private static List<BlockPos> walk(ServerLevel level, BlockPos start) {
        var seen = new HashSet<BlockPos>();
        var order = new ArrayList<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();

        seen.add(start.immutable());
        queue.add(start.immutable());

        while (!queue.isEmpty() && order.size() < MAX_WALK) {
            var pos = queue.poll();
            order.add(pos);

            for (var direction : Direction.values()) {
                var next = pos.relative(direction);

                if (seen.add(next) && level.getBlockState(next).getBlock() instanceof CryotankBlock) {
                    queue.add(next);
                }
            }
        }

        return order;
    }
}
