package com.human.common.gameplay.gene.machine.separator;

import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Dec 2 - the Gene Separator's item port as pipes and hoppers see it, through its port face only:
 * <ul>
 * <li>empty gene tubes go into the tube bay (as before);</li>
 * <li>[stated] "people want to be able to automate feeding syringes into the seperator": a filled syringe goes into the
 * SAMPLE slot while it is empty;</li>
 * <li>the syringe comes back out once it has nothing left to separate, so the next one can go in. Nothing else comes
 * out: finished tubes go to Gene Storage or stay in the output.</li>
 * </ul>
 */
final class SeparatorPort implements WorldlyContainer {

    private static final int[] NONE = {};

    private static final int[] SLOTS = buildSlots();

    private final GeneSeparatorBlockEntity separator;

    private final @Nullable Direction portFace;

    SeparatorPort(GeneSeparatorBlockEntity separator, @Nullable Direction portFace) {
        this.separator = separator;
        this.portFace = portFace;
    }

    private static int[] buildSlots() {
        var slots = new int[GeneSeparatorBlockEntity.BAY_SLOTS + 1];
        slots[0] = GeneSeparatorBlockEntity.SAMPLE_SLOT;

        for (var i = 0; i < GeneSeparatorBlockEntity.BAY_SLOTS; i++) {
            slots[i + 1] = GeneSeparatorBlockEntity.BAY_START + i;
        }

        return slots;
    }

    private static boolean isBay(int slot) {
        return slot >= GeneSeparatorBlockEntity.BAY_START && slot < GeneSeparatorBlockEntity.BAY_START + GeneSeparatorBlockEntity.BAY_SLOTS;
    }

    private boolean onFace(@Nullable Direction side) {
        return portFace != null && (side == null || side == portFace);
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return portFace != null && side == portFace ? SLOTS : NONE;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction side) {
        return onFace(side) && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction side) {
        return onFace(side) && slot == GeneSeparatorBlockEntity.SAMPLE_SLOT && separator.portGivesSample(stack);
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        if (isBay(slot)) {
            return GeneSeparatorBlockEntity.isEmptyTube(stack);
        }

        return slot == GeneSeparatorBlockEntity.SAMPLE_SLOT && separator.portAcceptsSample(stack);
    }

    @Override
    public int getContainerSize() {
        return separator.items().getContainerSize();
    }

    @Override
    public boolean isEmpty() {
        return separator.items().isEmpty();
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return separator.items().getItem(slot);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        return separator.items().removeItem(slot, amount);
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return separator.items().removeItemNoUpdate(slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        separator.items().setItem(slot, stack);
    }

    @Override
    public int getMaxStackSize() {
        return separator.items().getMaxStackSize();
    }

    @Override
    public void setChanged() {
        separator.items().setChanged();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return !separator.isRemoved();
    }

    @Override
    public void clearContent() {}
}
