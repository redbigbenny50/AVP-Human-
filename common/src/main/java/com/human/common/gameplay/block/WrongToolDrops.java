package com.human.common.gameplay.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Blocks that hold things (machines, chests, batteries) keep their contents in the item they drop. They need the right
 * tool to drop at all, and with the wrong one vanilla drops nothing, so everything inside was lost. Called from
 * playerWillDestroy, this drops the block with its contents anyway when the player lacks the tool. With the right tool
 * vanilla drops it as usual, so nothing drops twice.
 */
public final class WrongToolDrops {

    private WrongToolDrops() {
        throw new UnsupportedOperationException();
    }

    public static void dropIfWrongTool(Level level, BlockPos pos, BlockState state, Player player) {
        if (
            level.isClientSide
                || player.isCreative()
                || !state.requiresCorrectToolForDrops()
                || player.hasCorrectToolForDrops(state)
        ) {
            return;
        }

        var blockEntity = level.getBlockEntity(pos);

        if (blockEntity == null) {
            return;
        }

        Block.dropResources(state, level, pos, blockEntity, player, player.getMainHandItem());
    }
}
