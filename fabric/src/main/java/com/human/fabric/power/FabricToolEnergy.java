package com.human.fabric.power;

import com.human.common.gameplay.item.power.ToolCharge;
import com.human.common.registry.init.item.HumanItems;
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import team.reborn.energy.api.EnergyStorage;

/**
 * The wiring tool and gene reader as Team Reborn Energy items on Fabric ([stated] Nov 13), so the charging hub's plate
 * (through {@link FabricItemEnergyBridge}) and other mods' chargers can fill them. RECEIVE ONLY: a tool is never a
 * power source. As with the batteries, the change goes back through the context, inside the caller's transaction.
 * Registered beside the batteries (see {@link FabricBatteryEnergy#register}).
 */
public final class FabricToolEnergy implements EnergyStorage {

    private final ContainerItemContext context;

    private FabricToolEnergy(ContainerItemContext context) {
        this.context = context;
    }

    public static void register() {
        EnergyStorage.ITEM.registerForItems(
            (stack, context) -> new FabricToolEnergy(context),
            HumanItems.WIRING_TOOL.get(),
            HumanItems.GENE_READER.get()
        );
    }

    @Override
    public boolean supportsInsertion() {
        return true;
    }

    @Override
    public long insert(long maxAmount, TransactionContext transaction) {
        if (context.getAmount() != 1) {
            return 0L;
        }

        var stack = context.getItemVariant().toStack();
        var moved = ToolCharge.receive(stack, maxAmount, false);

        return moved > 0L && context.exchange(ItemVariant.of(stack), 1, transaction) == 1 ? moved : 0L;
    }

    @Override
    public boolean supportsExtraction() {
        return false;
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        return 0L;
    }

    @Override
    public long getAmount() {
        return ToolCharge.getStored(context.getItemVariant().toStack());
    }

    @Override
    public long getCapacity() {
        return ToolCharge.CAPACITY;
    }
}
