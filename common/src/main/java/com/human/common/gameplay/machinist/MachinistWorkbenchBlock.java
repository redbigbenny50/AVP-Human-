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
 * The Machinist's Workbench. [stated] Nov 16 - stonecutter-style like the electronics workstation, with two tabs,
 * Machines and Upgrades: it builds the base edition of each machine and the upgrade cards from what its storage holds,
 * crafting basic parts on the way (see {@link com.human.common.gameplay.workstation.MachinistCrafting}). UNPOWERED,
 * keeps its storage when broken, and is the Machinist colonist's job site.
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
