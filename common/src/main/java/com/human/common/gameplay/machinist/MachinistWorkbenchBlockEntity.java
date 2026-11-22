package com.human.common.gameplay.machinist;

import com.human.common.gameplay.block.entity.workstation.ElectronicsWorkstationBlockEntity;
import com.human.common.registry.init.HumanMachinist;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * [stated] Nov 16 - the Machinist's Workbench's storage: the electronics workstation's (56 slots, hoppers fill it but
 * never empty it, kept on the item when broken) opening the workbench's own menu.
 */
public class MachinistWorkbenchBlockEntity extends ElectronicsWorkstationBlockEntity {

    public MachinistWorkbenchBlockEntity(BlockPos pos, BlockState state) {
        super(HumanMachinist.WORKBENCH_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory, @NotNull Player player) {
        return new MachinistWorkbenchMenu(containerId, inventory, this);
    }
}
