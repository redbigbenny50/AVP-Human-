package com.human.common.gameplay.power;

import net.minecraft.world.item.ItemStack;

/**
 * Pushes FE into an item held by one of our machines, ours or any other mod's. A loader hook because common has no item
 * energy API: NeoForge uses its capability, Fabric would need Team Reborn Energy (not a dependency yet). With no bridge
 * installed, items are held but nothing transfers, so Fabric charges nothing for now.
 */
public final class ItemEnergyBridge {

    private static Bridge bridge = new Bridge() {};

    private ItemEnergyBridge() {}

    public static void setBridge(Bridge newBridge) {
        bridge = newBridge == null ? new Bridge() {} : newBridge;
    }

    /** True when this stack can accept any energy at all - used to decide whether the pad should take it. */
    public static boolean canCharge(ItemStack stack) {
        return !stack.isEmpty() && bridge.canCharge(StackSlot.readOnly(stack));
    }

    /**
     * Takes a slot, not a stack ({@link StackSlot}): Fabric needs somewhere to write the modified stack.
     *
     * @return how much was actually accepted, so the machine only bills itself for that. Never more than offered.
     */
    public static long charge(StackSlot slot, long amount) {
        if (slot == null || slot.get().isEmpty() || amount <= 0L) {
            return 0L;
        }

        return Math.max(0L, Math.min(amount, bridge.charge(slot, amount)));
    }

    /**
     * Whether {@code stack} is an energy item that can give power (a battery a machine can run from). True for an empty
     * one too, since slot eligibility doesn't depend on charge.
     */
    public static boolean canDischarge(ItemStack stack) {
        return !stack.isEmpty() && bridge.canDischarge(StackSlot.readOnly(stack));
    }

    /**
     * Draws up to {@code amount} from the item in {@code slot}, writing the drained stack back through the slot.
     * Returns what was actually drawn - never more than asked, never negative.
     */
    public static long discharge(StackSlot slot, long amount) {
        if (slot == null || slot.get().isEmpty() || amount <= 0L) {
            return 0L;
        }

        return Math.max(0L, Math.min(amount, bridge.discharge(slot, amount)));
    }

    /** 0-1 for a display bar, or -1 when the item does not report a capacity. */
    public static float chargeFraction(ItemStack stack) {
        return stack.isEmpty() ? -1.0F : bridge.chargeFraction(StackSlot.readOnly(stack));
    }

    public interface Bridge {

        default boolean canCharge(StackSlot slot) {
            return false;
        }

        default long charge(StackSlot slot, long amount) {
            return 0L;
        }

        default boolean canDischarge(StackSlot slot) {
            return false;
        }

        default long discharge(StackSlot slot, long amount) {
            return 0L;
        }

        default float chargeFraction(StackSlot slot) {
            return -1.0F;
        }
    }
}
