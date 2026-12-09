package com.human.neoforge.power;

import com.human.common.gameplay.item.power.ToolCharge;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * The wiring tool and gene reader as NeoForge energy items, so the charging hub (via {@link NeoForgeItemEnergyBridge})
 * and other mods' chargers can fill them. Receive only: a tool is never a power source. Registered beside the batteries
 * (see {@link NeoForgeBatteryEnergy#register}).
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
