package com.human.common.gameplay.aquarium;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Nov 2 - forms lab aquarium tanks. Adapted from the cryotank's formation (Oct 1-2), which settled the data rules.
 * <h2>Shape</h2> [stated] Nov 2: tank blocks form one tank when they fill a SOLID box. [stated] Nov 28: the limit was
 * raised from 7 x 5 x 5, and then to 20 x 18 x 20 - each horizontal side at most 20, the height at most 18 - "so it can
 * accomodate larger mobs". Any other cluster (an L, a hole, too big) is not one tank: every block in it is its own
 * 1x1x1 tank until the player finishes the shape.
 * <h2>When it runs</h2> On every place and break, never from a tick - and it never skips, so no block is left pointing
 * at a master that is gone. A 20x18x20 box spans at most 9 chunks; its 7,200 blocks are walked once per place or break,
 * which is the whole cost of the larger limit.
 * <h2>Nothing is lost</h2> Every master's fish and decorations are lifted out first and put back into whichever new
 * tank now covers their old master; only what no longer fits is dropped there as items.
 */
public final class AquariumFormation {

    public static final int MAX_LONG = 20;

    public static final int MAX_SHORT = 20;

    public static final int MAX_HEIGHT = 18;

    /** One more than the largest legal tank, so an over-size cluster is noticed instead of walked forever. */
    private static final int MAX_WALK = MAX_LONG * MAX_SHORT * MAX_HEIGHT + 1;

    private AquariumFormation() {}

    /** Re-forms the cluster containing {@code start}. Does nothing if {@code start} is not a tank block. */
    public static void reform(ServerLevel level, BlockPos start) {
        if (!(level.getBlockState(start).getBlock() instanceof AquariumTankBlock)) {
            return;
        }

        var cluster = walk(level, start);

        record Held(
            BlockPos oldMaster,
            List<ItemStack> items
        ) {}

        var held = new ArrayList<Held>();
        var facing = level.getBlockState(start).getValue(AquariumTankBlock.FACING);

        for (var pos : cluster) {
            if (level.getBlockEntity(pos) instanceof AquariumTankBlockEntity tank && tank.isMaster()) {
                var items = tank.takeAll();

                if (!items.isEmpty()) {
                    held.add(new Held(pos, items));
                }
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
        var isBox = cluster.size() < MAX_WALK && Math.max(sx, sz) <= MAX_LONG && Math.min(sx, sz) <= MAX_SHORT
            && sy <= MAX_HEIGHT && (long) sx * sy * sz == cluster.size();
        var boxMaster = new BlockPos(minX, minY, minZ);

        // The whole tank shares one facing (the readout runs along one front): the master's, if it is a tank block.
        if (isBox && level.getBlockState(boxMaster).getBlock() instanceof AquariumTankBlock) {
            facing = level.getBlockState(boxMaster).getValue(AquariumTankBlock.FACING);
        }

        for (var pos : cluster) {
            var state = level.getBlockState(pos);

            if (state.getBlock() instanceof AquariumTankBlock block) {
                // ⚠ The SAME block in a new state: onPlace/onRemove see their own block and do nothing, the block
                // entity
                // survives, and UPDATE_CLIENTS without neighbour updates keeps this from cascading (as the cryotank).
                var look = isBox
                    ? block.shapeState(true, facing, pos.getX() - minX, pos.getY() - minY, pos.getZ() - minZ, sx, sy, sz)
                    : block.shapeState(false, state.getValue(AquariumTankBlock.FACING), 0, 0, 0, 1, 1, 1);

                if (look != state) {
                    level.setBlock(pos, look, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
                }
            }

            if (level.getBlockEntity(pos) instanceof AquariumTankBlockEntity tank) {
                var changed = isBox ? tank.setShape(boxMaster, sx, sy, sz) : tank.setShape(pos, 1, 1, 1);

                if (changed) {
                    tank.markUpdated();
                }
            }
        }

        for (var h : held) {
            var target = isBox ? boxMaster : h.oldMaster();
            var rest = level.getBlockEntity(target) instanceof AquariumTankBlockEntity tank ? tank.putBack(h.items()) : h.items();
            drop(level, h.oldMaster(), rest);
        }
    }

    /**
     * Re-forms every distinct cluster touching {@code pos} after a block was broken out of a tank, then puts what that
     * block's master held back into the tank that is left (the first neighbouring tank); what does not fit drops here.
     */
    public static void reformAround(ServerLevel level, BlockPos pos, List<ItemStack> held) {
        Set<BlockPos> done = new HashSet<>();
        AquariumTankBlockEntity home = null;

        for (var direction : Direction.values()) {
            var neighbour = pos.relative(direction);

            if (done.contains(neighbour) || !(level.getBlockState(neighbour).getBlock() instanceof AquariumTankBlock)) {
                continue;
            }

            done.addAll(walk(level, neighbour));
            reform(level, neighbour);

            if (home == null && level.getBlockEntity(neighbour) instanceof AquariumTankBlockEntity tank) {
                home = tank.master();
            }
        }

        var rest = home != null ? home.putBack(held) : held;
        drop(level, pos, rest);
    }

    private static void drop(ServerLevel level, BlockPos pos, List<ItemStack> items) {
        for (var item : items) {
            if (!item.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, item);
            }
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

                if (seen.add(next) && level.getBlockState(next).getBlock() instanceof AquariumTankBlock) {
                    queue.add(next);
                }
            }
        }

        return order;
    }
}
