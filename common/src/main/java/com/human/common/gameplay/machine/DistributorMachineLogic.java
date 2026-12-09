package com.human.common.gameplay.machine;

import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import com.human.common.gameplay.distributor.DistributorBlockEntity;
import com.human.common.gameplay.vapor.VaporKind;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;

/**
 * The distributor as the shared machine loop sees it: a one-tick job, repeated. {@link #work} answers 1 on every tick
 * it should pour, the machine asks the grid for its power, and {@link #finish} pours on the tick the grid paid. With no
 * power nothing is poured or lost. Speed cards do nothing; efficiency cards still cut the draw.
 */
public final class DistributorMachineLogic implements MachineLogic {

    @Override
    public int work(ElectricMachineBlockEntity machine, Level level) {
        return machine instanceof DistributorBlockEntity distributor && distributor.wantsToPour(level) ? 1 : 0;
    }

    @Override
    public void finish(ElectricMachineBlockEntity machine, Level level) {
        if (machine instanceof DistributorBlockEntity distributor) {
            distributor.pourOne();
        }
    }

    /** Tanks in from the side: only filled vapor tanks, never the empty aluminum tank. */
    @Override
    public boolean accepts(ElectricMachineBlockEntity machine, Level level, ItemStack stack) {
        return VaporKind.fromTank(stack) != null;
    }

    /** Liquid in on top: only liquids that make a vapor, or anything else would sit in the tank forever. */
    @Override
    public boolean acceptsFluid(ElectricMachineBlockEntity machine, Level level, Fluid fluid) {
        return VaporKind.fromFluid(fluid) != null;
    }
}
