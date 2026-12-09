package com.human.common.gameplay.power;

import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/**
 * One item slot, as something an energy API can write back through. NeoForge mutates the stack in place, but Fabric's
 * {@code EnergyStorage.ITEM} needs a {@code ContainerItemContext} to return the changed stack;
 * {@code withConstant(stack)} reports success and drops the charge. Like Oritech's {@code StackContext}: a stack plus a
 * write-back, with Fabric's context built at the loader boundary.
 */
public final class StackSlot {

    private final Supplier stack;

    private final Consumer<ItemStack> writeBack;

    public StackSlot(Supplier stack, Consumer<ItemStack> writeBack) {
        this.stack = stack;
        this.writeBack = writeBack;
    }

    /** A slot that can be read but never written - for a query where no transfer will happen. */
    public static StackSlot readOnly(ItemStack stack) {
        return new StackSlot(() -> stack, ignored -> {});
    }

    public ItemStack get() {
        var current = stack.get();

        return current == null ? ItemStack.EMPTY : current;
    }

    /** Call after any successful transfer, even when the loader mutated in place - it is a no-op if it did. */
    public void set(ItemStack updated) {
        writeBack.accept(updated == null ? ItemStack.EMPTY : updated);
    }

    @FunctionalInterface
    public interface Supplier {

        ItemStack get();
    }
}
