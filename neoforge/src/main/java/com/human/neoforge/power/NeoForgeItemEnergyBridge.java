package com.human.neoforge.power;

import com.human.common.gameplay.power.ItemEnergyBridge;
import com.human.common.gameplay.power.StackSlot;
import net.neoforged.neoforge.capabilities.Capabilities;

/**
 * The NeoForge half of item charging: FE through NeoForge's energy capability, so any mod's chargeable item works. It
 * must be installed from the mod entrypoint or the pad charges nothing. The capability speaks {@code int}, so every
 * offer is clamped to {@link Integer#MAX_VALUE} first; an overflow would look like a drain.
 */
public final class NeoForgeItemEnergyBridge implements ItemEnergyBridge.Bridge {

    private NeoForgeItemEnergyBridge() {}

    public static void install() {
        ItemEnergyBridge.setBridge(new NeoForgeItemEnergyBridge());
    }

    @Override
    public boolean canCharge(StackSlot slot) {
        var energy = slot.get().getCapability(Capabilities.EnergyStorage.ITEM);

        return energy != null && energy.canReceive() && energy.getEnergyStored() < energy.getMaxEnergyStored();
    }

    @Override
    public long charge(StackSlot slot, long amount) {
        var energy = slot.get().getCapability(Capabilities.EnergyStorage.ITEM);

        if (energy == null || !energy.canReceive()) {
            return 0L;
        }

        var offer = (int) Math.min(amount, Integer.MAX_VALUE);
        var accepted = energy.receiveEnergy(offer, false);

        // The capability changed the stack in place, but the slot is told anyway so machines get the same signal on
        // both
        // loaders.
        if (accepted > 0) {
            slot.set(slot.get());
        }

        return accepted;
    }

    @Override
    public boolean canDischarge(StackSlot slot) {
        var energy = slot.get().getCapability(Capabilities.EnergyStorage.ITEM);
        return energy != null && energy.canExtract();
    }

    /** The mirror of {@link #charge}, with the same int clamp. */
    @Override
    public long discharge(StackSlot slot, long amount) {
        var energy = slot.get().getCapability(Capabilities.EnergyStorage.ITEM);

        if (energy == null || !energy.canExtract()) {
            return 0L;
        }

        var request = (int) Math.min(amount, Integer.MAX_VALUE);
        var drawn = energy.extractEnergy(request, false);

        if (drawn > 0) {
            slot.set(slot.get());
        }

        return drawn;
    }

    @Override
    public float chargeFraction(StackSlot slot) {
        var energy = slot.get().getCapability(Capabilities.EnergyStorage.ITEM);

        if (energy == null || energy.getMaxEnergyStored() <= 0) {
            return -1.0F;
        }

        return (float) energy.getEnergyStored() / energy.getMaxEnergyStored();
    }
}
