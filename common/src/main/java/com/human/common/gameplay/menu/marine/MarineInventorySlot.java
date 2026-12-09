package com.human.common.gameplay.menu.marine;

import com.human.common.registry.init.HumanDataComponents;
import com.human.mixin.MixinSlot_MutablePosition;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * A marine inventory slot that refuses to give up issued gear. Gear flagged {@code MARINE_OWNED} (also kept out
 * of death drops) can be seen but not taken or overwritten; anything the player handed over acts like a chest
 * slot. The flag is a data component, so the client predicts the lock instead of snapping back.
 */
public class MarineInventorySlot extends Slot {

    /** Which pack row this slot belongs to. Fixed for the menu's life: scrolling moves the slot, never reassigns it. */
    private final int packRow;

    private boolean visible = true;

    public MarineInventorySlot(Container container, int slotIndex, int packRow, int x, int y) {
        super(container, slotIndex, x, y);

        this.packRow = packRow;
    }

    public int getPackRow() {
        return packRow;
    }

    /**
     * Hides a slot scrolled out of the window. An inactive slot is neither drawn nor hit-tested, but
     * {@code moveItemStackTo} still visits it, so shift-click fills hidden rows too.
     */
    @Override
    public boolean isActive() {
        return visible;
    }

    public void placeAt(int x, int y, boolean visible) {
        this.visible = visible;

        ((MixinSlot_MutablePosition) (Object) this).setX(x);
        ((MixinSlot_MutablePosition) (Object) this).setY(y);
    }

    public static boolean isIssuedGear(ItemStack itemStack) {
        return !itemStack.isEmpty() && itemStack.getOrDefault(HumanDataComponents.MARINE_OWNED.get(), false);
    }

    public boolean isLocked() {
        return isIssuedGear(getItem());
    }

    @Override
    public boolean mayPickup(@NotNull Player player) {
        return !isLocked();
    }

    /**
     * Judged on what is already in the slot: swapping something over issued gear would destroy it as surely as
     * taking it.
     */
    @Override
    public boolean mayPlace(@NotNull ItemStack itemStack) {
        return !isLocked();
    }
}
