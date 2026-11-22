package com.human.common.gameplay.machinist;

import com.human.common.gameplay.block.entity.workstation.ElectronicsWorkstationBlockEntity;
import com.human.common.gameplay.menu.workstation.ElectronicsWorkstationMenu;
import com.human.common.gameplay.workstation.MachinistCrafting;
import com.human.common.registry.init.HumanMachinist;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;

/**
 * [stated] Nov 16 - the Machinist's Workbench's menu: the electronics workstation's menu (same storage, same layout,
 * same craft-by-picking) working from the workbench's own lists, {@link MachinistCrafting#BENCH}.
 */
public class MachinistWorkbenchMenu extends ElectronicsWorkstationMenu {

    public MachinistWorkbenchMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, new SimpleContainer(ElectronicsWorkstationBlockEntity.SIZE));
    }

    public MachinistWorkbenchMenu(int containerId, Inventory inventory, Container storage) {
        super(HumanMachinist.WORKBENCH_MENU.get(), MachinistCrafting.BENCH, containerId, inventory, storage);
    }
}
