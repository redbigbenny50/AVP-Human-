package com.human.common.gameplay.uranium;

import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.machine.ElectricMachineKind;
import com.human.common.registry.init.HumanUraniumProcessor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Uranium Processor block ([stated] Nov 12): a 1 x 1 machine in every way - facing, the off / on / working states,
 * the screen, the back breaker and spilling its contents when broken are all the shared machine block's. It differs
 * only in being drawn by its animated geo model (lid, rotor, screen) instead of a block model, and in having three
 * editions: standard (crafted), Weyland-Yutani and USCM (fabricator).
 */
public class UraniumProcessorBlock extends ElectricMachineBlock {

    private final HumanUraniumProcessor.Edition edition;

    public UraniumProcessorBlock(Properties properties, HumanUraniumProcessor.Edition edition) {
        super(properties, ElectricMachineKind.URANIUM_PROCESSOR);
        this.edition = edition;
    }

    public HumanUraniumProcessor.Edition edition() {
        return edition;
    }

    /** The geo model draws it; the block model only supplies the breaking particles. */
    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new UraniumProcessorBlockEntity(blockPos, blockState);
    }
}
