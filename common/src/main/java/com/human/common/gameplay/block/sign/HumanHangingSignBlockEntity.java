package com.human.common.gameplay.block.sign;

import com.human.common.registry.init.HumanSigns;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A hanging sign of ours. Extends vanilla's hanging sign because the client picks the hanging-sign edit screen and the
 * shorter text lines by {@code instanceof HangingSignBlockEntity}. Vanilla's constructor uses vanilla's type, so
 * {@link #getType} answers ours (renderer lookup, save id and update packet read it there).
 */
public class HumanHangingSignBlockEntity extends HangingSignBlockEntity {

    public HumanHangingSignBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public BlockEntityType<?> getType() {
        return HumanSigns.HANGING_SIGN_BLOCK_ENTITY.get();
    }

    /**
     * The chunk checks a block entity's type against the block under it on every state change and rebuilds it (wiping
     * the text) on a mismatch; vanilla's hanging-sign type lists only vanilla blocks, so ask our own type.
     */
    @Override
    public boolean isValidBlockState(net.minecraft.world.level.block.state.BlockState state) {
        return getType().isValid(state);
    }
}
