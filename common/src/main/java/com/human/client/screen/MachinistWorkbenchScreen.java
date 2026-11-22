package com.human.client.screen;

import com.human.common.gameplay.menu.workstation.ElectronicsWorkstationMenu;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * [stated] Nov 16 - the Machinist's Workbench: the electronics workstation's screen with its own two tabs down the
 * left, Machines and Upgrades. The Upgrades tab shows {@code #avp_human:machinist_upgrades}; everything else is on
 * Machines.
 */
public class MachinistWorkbenchScreen extends ElectronicsWorkstationScreen {

    private static final int TAB_MACHINES = 0;

    private static final int TAB_UPGRADES = 1;

    /** The tab last used at a workbench, while the game runs - separate from the electronics workstation's. */
    private static int lastTab = TAB_MACHINES;

    public MachinistWorkbenchScreen(ElectronicsWorkstationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected boolean onTab(ItemStack item, int tab) {
        var upgrade = item.is(HumanItemTags.MACHINIST_UPGRADES);

        return tab == TAB_UPGRADES ? upgrade : !upgrade;
    }

    @Override
    protected int rememberedTab() {
        return lastTab;
    }

    @Override
    protected void rememberTab(int tab) {
        lastTab = tab;
    }

    @Override
    protected Component tabName(int index) {
        return Component.translatable(
            index == TAB_UPGRADES ? "gui.avp_human.machinist_workbench.tab.upgrades" : "gui.avp_human.machinist_workbench.tab.machines"
        );
    }

    @Override
    protected ItemStack tabIcon(int index) {
        return index == TAB_UPGRADES
            ? new ItemStack(com.human.common.registry.init.item.HumanItems.SPEED_UPGRADE.get())
            : new ItemStack(com.human.common.registry.init.item.HumanBlockItems.ELECTRIC_FURNACE.get());
    }
}
