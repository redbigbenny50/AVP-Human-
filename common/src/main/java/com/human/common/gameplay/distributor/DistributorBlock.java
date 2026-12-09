package com.human.common.gameplay.distributor;

import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.machine.ElectricMachineKind;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The distributor block: a tier-1 machine like the press, hydrator, freezer and grinder, with
 * {@link DistributorBlockEntity} as its block entity. Facing, light states, the screen, buckets, the back breaker and
 * spilling contents when broken all come from the shared machine block.
 */
public class DistributorBlock extends ElectricMachineBlock {

    public DistributorBlock(Properties properties) {
        super(properties, ElectricMachineKind.DISTRIBUTOR);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new DistributorBlockEntity(blockPos, blockState);
    }
}
