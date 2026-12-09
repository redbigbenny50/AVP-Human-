package com.human.common.gameplay.menu.marine;

import com.blib.api.common.inventory.v1.BLibInventory;
import com.human.common.gameplay.entity.living.human.marine.Marine;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * Presents a marine's {@link BLibInventory} to the container-menu system, all of it. Issued gear is shown and locked by
 * {@link MarineInventorySlot}, not split off: every AI package (including {@code GunStrategy}'s reload) searches
 * {@code getInventory()}, so anything moved out would be invisible to the marine.
 */
public class MarineInventoryContainer implements Container {

    /** How close a player has to stay to keep the screen open, as for a chest. */
    private static final double MAXIMUM_INTERACTION_DISTANCE = 8.0;

    private final Marine marine;

    private final BLibInventory inventory;

    public MarineInventoryContainer(Marine marine) {
        this.marine = marine;
        this.inventory = marine.getInventory();
    }

    @Override
    public int getContainerSize() {
        return inventory.getSize();
    }

    @Override
    public boolean isEmpty() {
        for (var slotIndex = 0; slotIndex < inventory.getSize(); slotIndex++) {
            if (!inventory.isSlotEmpty(slotIndex)) {
                return false;
            }
        }

        return true;
    }

    @Override
    public @NotNull ItemStack getItem(int slotIndex) {
        return inventory.getItemStack(slotIndex);
    }

    @Override
    public @NotNull ItemStack removeItem(int slotIndex, int count) {
        var itemStack = inventory.getItemStack(slotIndex);

        if (itemStack.isEmpty() || count <= 0) {
            return ItemStack.EMPTY;
        }

        var removed = itemStack.split(count);

        // split() mutated the stack in place, so the slot has to be written back even though the object in it did not
        // change - that write is what re-files the entry, and what clears it out of the item index if it is now empty.
        inventory.setItemStack(slotIndex, itemStack);

        return removed;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slotIndex) {
        var itemStack = inventory.getItemStack(slotIndex);

        inventory.setItemStack(slotIndex, ItemStack.EMPTY);

        return itemStack;
    }

    @Override
    public void setItem(int slotIndex, @NotNull ItemStack itemStack) {
        inventory.setItemStack(slotIndex, itemStack);
    }

    /**
     * Re-files every slot in the inventory's item index. Menu code may change live stacks and only report a change,
     * which leaves the index (read by {@code hasItem} and the AI's sensors) stale, so a marine could miss its own gear.
     */
    @Override
    public void setChanged() {
        for (var slotIndex = 0; slotIndex < inventory.getSize(); slotIndex++) {
            inventory.setItemStack(slotIndex, inventory.getItemStack(slotIndex));
        }
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return marine.isAlive()
            && !marine.isRemoved()
            && marine.distanceToSqr(player) <= MAXIMUM_INTERACTION_DISTANCE * MAXIMUM_INTERACTION_DISTANCE;
    }

    @Override
    public void clearContent() {
        inventory.clear();
    }

    public Marine getMarine() {
        return marine;
    }
}
