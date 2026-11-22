package com.human.neoforge.power;

import com.human.common.gameplay.item.power.ToolCharge;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The wiring tool and gene reader as NeoForge energy items ([stated] Nov 13), so the charging hub's plate (through
 * {@link NeoForgeItemEnergyBridge}) and any other mod's charger can fill them. RECEIVE ONLY: a tool is never a power
 * source, so no machine's battery slot will take one and drain it. Registered beside the batteries (see
 * {@link NeoForgeBatteryEnergy#register}).
 */
public final class NeoForgeToolEnergy implements IEnergyStorage {

    private final ItemStack stack;

    private NeoForgeToolEnergy(ItemStack stack) {
        this.stack = stack;
    }

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerItem(
            Capabilities.EnergyStorage.ITEM,
            (stack, context) -> new NeoForgeToolEnergy(stack),
            HumanItems.WIRING_TOOL.get(),
            HumanItems.GENE_READER.get()
        );
    }

    @Override
    public int receiveEnergy(int toReceive, boolean simulate) {
        return (int) ToolCharge.receive(stack, toReceive, simulate);
    }

    @Override
    public int extractEnergy(int toExtract, boolean simulate) {
        return 0;
    }

    @Override
    public int getEnergyStored() {
        return (int) ToolCharge.getStored(stack);
    }

    @Override
    public int getMaxEnergyStored() {
        return (int) ToolCharge.CAPACITY;
    }

    @Override
    public boolean canExtract() {
        return false;
    }

    @Override
    public boolean canReceive() {
        return true;
    }
}
