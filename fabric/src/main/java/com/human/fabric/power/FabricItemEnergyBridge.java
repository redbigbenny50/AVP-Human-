package com.human.fabric.power;

import com.human.common.gameplay.power.ItemEnergyBridge;
import com.human.common.gameplay.power.StackSlot;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleVariantStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.minecraft.world.item.ItemStack;
import team.reborn.energy.api.EnergyStorage;
import team.reborn.energy.api.EnergyStorageUtil;

/**
 * The Fabric half of item charging, through Team Reborn Energy. Not {@code ContainerItemContext.withConstant}: its
 * storage is disconnected from the real slot, so the charge is silently discarded. {@code ofSingleSlot} over a
 * storage on our slot is used instead. Each transfer gets its own short transaction, committed only on success.
 * This API is {@code long} throughout, so no int clamp is needed.
 */
public final class FabricItemEnergyBridge implements ItemEnergyBridge.Bridge {

    private FabricItemEnergyBridge() {}

    public static void install() {
        ItemEnergyBridge.setBridge(new FabricItemEnergyBridge());
    }

    @Override
    public boolean canCharge(StackSlot slot) {
        // Takes a bare stack: the one part of this API that needs no context.
        return EnergyStorageUtil.isEnergyStorage(slot.get());
    }

    @Override
    public long charge(StackSlot slot, long amount) {
        var storage = find(slot);

        if (storage == null || !storage.supportsInsertion()) {
            return 0L;
        }

        try (var transaction = Transaction.openOuter()) {
            var inserted = storage.insert(amount, transaction);

            if (inserted <= 0L) {
                return 0L;
            }

            transaction.commit();

            return inserted;
        }
    }

    @Override
    public boolean canDischarge(StackSlot slot) {
        var storage = find(slot);
        return storage != null && storage.supportsExtraction();
    }

    /** The mirror of {@link #charge}: one short transaction, committed only when something was actually drawn. */
    @Override
    public long discharge(StackSlot slot, long amount) {
        var storage = find(slot);

        if (storage == null || !storage.supportsExtraction()) {
            return 0L;
        }

        try (var transaction = Transaction.openOuter()) {
            var extracted = storage.extract(amount, transaction);

            if (extracted <= 0L) {
                return 0L;
            }

            transaction.commit();

            return extracted;
        }
    }

    @Override
    public float chargeFraction(StackSlot slot) {
        var storage = find(slot);

        if (storage == null || storage.getCapacity() <= 0L) {
            return -1.0F;
        }

        return (float) storage.getAmount() / storage.getCapacity();
    }

    /** Builds a context whose main slot IS our slot, so an insert lands back where it came from. */
    private static EnergyStorage find(StackSlot slot) {
        var stack = slot.get();

        if (stack.isEmpty()) {
            return null;
        }

        return EnergyStorage.ITEM.find(stack, ContainerItemContext.ofSingleSlot(new SlotStorage(slot)));
    }

    /**
     * A one-slot storage view over {@link StackSlot}. When the energy API changes the stack's components it swaps
     * the variant here, and {@link #onFinalCommit} writes it back to our stack; without that the charge vanishes.
     */
    private static final class SlotStorage extends SingleVariantStorage<ItemVariant> {

        private final StackSlot slot;

        private SlotStorage(StackSlot slot) {
            this.slot = slot;
            this.variant = ItemVariant.of(slot.get());
            this.amount = slot.get().getCount();
        }

        // getBlankVariant, not getBlankResource: that is the abstract method of SingleVariantStorage.
        @Override
        protected ItemVariant getBlankVariant() {
            return ItemVariant.blank();
        }

        @Override
        protected long getCapacity(ItemVariant variant) {
            return variant.getItem().getDefaultMaxStackSize();
        }

        @Override
        protected void onFinalCommit() {
            slot.set(variant.isBlank() || amount <= 0L ? ItemStack.EMPTY : variant.toStack((int) amount));
        }
    }
}
