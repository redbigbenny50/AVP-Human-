package com.human.common.gameplay.storage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * [stated] Nov 16 - "machines keep storage liquids etc when broken": shared plumbing for a block entity that puts the
 * contents of one or more containers onto its dropped item as {@code minecraft:container}, one after another in a fixed
 * order, and reads them back on placement. Written only when something is in them, so an empty machine still stacks
 * with a new one.
 * <p>
 * ⚠ The ORDER of the containers is the save format. Add new containers at the END, never in the middle, or a machine
 * carried before the change would load its items into the wrong slots.
 * </p>
 */
public final class KeptContents {

    private KeptContents() {}

    public static boolean any(Container... containers) {
        for (var container : containers) {
            if (!container.isEmpty()) {
                return true;
            }
        }

        return false;
    }

    /** All the containers, in order, as one {@code minecraft:container} - or nothing when they are all empty. */
    public static void collect(DataComponentMap.Builder components, Container... containers) {
        if (!any(containers)) {
            return;
        }

        var all = NonNullList.withSize(size(containers), ItemStack.EMPTY);
        var at = 0;

        for (var container : containers) {
            for (var slot = 0; slot < container.getContainerSize(); slot++) {
                all.set(at++, container.getItem(slot).copy());
            }
        }

        components.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(all));
    }

    /**
     * Fills the containers back, in the same order, from a placed item's {@code minecraft:container} (pass
     * {@code input.get(DataComponents.CONTAINER)}). Slots past the end of a shorter saved list stay empty.
     */
    public static void apply(@org.jetbrains.annotations.Nullable ItemContainerContents contents, Container... containers) {
        if (contents == null) {
            return;
        }

        var all = NonNullList.withSize(size(containers), ItemStack.EMPTY);

        contents.copyInto(all);

        var at = 0;

        for (var container : containers) {
            for (var slot = 0; slot < container.getContainerSize(); slot++) {
                container.setItem(slot, all.get(at++));
            }
        }
    }

    /**
     * Creative mode skips the loot table. A block entity holding anything still drops as its item with everything in
     * it, the way a shulker box does.
     */
    public static void dropCreative(Level level, BlockPos pos, Player player, Block block, BlockEntity entity, boolean holdsAnything) {
        if (level.isClientSide || !player.isCreative() || !holdsAnything) {
            return;
        }

        var stack = new ItemStack(block);

        stack.applyComponents(entity.collectComponents());

        var drop = new ItemEntity(level, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, stack);

        drop.setDefaultPickUpDelay();
        level.addFreshEntity(drop);
    }

    private static int size(Container... containers) {
        var size = 0;

        for (var container : containers) {
            size += container.getContainerSize();
        }

        return size;
    }
}
