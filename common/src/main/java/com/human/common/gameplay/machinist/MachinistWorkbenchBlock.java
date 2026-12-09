package com.human.common.gameplay.machinist;

import com.human.common.gameplay.block.ElectronicsWorkstationBlock;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Machinist's Workbench: stonecutter-style with Machines and Upgrades tabs, building base machines and upgrade
 * cards from its storage, crafting basic parts on the way (see
 * {@link com.human.common.gameplay.workstation.MachinistCrafting}). Unpowered, keeps its storage when broken, and is
 * the Machinist colonist's job site.
 */
public class MachinistWorkbenchBlock extends ElectronicsWorkstationBlock {

    public static final MapCodec<MachinistWorkbenchBlock> CODEC = simpleCodec(MachinistWorkbenchBlock::new);

    public MachinistWorkbenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new MachinistWorkbenchBlockEntity(pos, state);
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }
}
