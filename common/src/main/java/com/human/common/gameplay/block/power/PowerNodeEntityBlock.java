package com.human.common.gameplay.block.power;

import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.gameplay.power.PowerSystem;
import com.human.common.gameplay.power.grid.PowerGridExploreUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class PowerNodeEntityBlock<T extends PowerNodeBlockEntity & PowerNode> extends BaseEntityBlock {

    /** A power block broken with the wrong tool still drops itself with its charge and contents (WrongToolDrops). */
    @Override
    public @NotNull BlockState playerWillDestroy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @NotNull net.minecraft.world.entity.player.Player player
    ) {
        com.human.common.gameplay.block.WrongToolDrops.dropIfWrongTool(level, pos, state, player);

        return super.playerWillDestroy(level, pos, state, player);
    }

    /**
     * Holding the wiring tool skips the block's own right-click (SKIP_DEFAULT_BLOCK_INTERACTION) so the tool's useOn
     * always sees it; otherwise blocks with screens, like the desk terminal, swallow the click and binding fails.
     * Blocks with their own item handling ask {@link #isWiringTool} first.
     */
    @Override
    protected @NotNull net.minecraft.world.ItemInteractionResult useItemOn(
        @NotNull net.minecraft.world.item.ItemStack stack,
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull net.minecraft.world.entity.player.Player player,
        @NotNull net.minecraft.world.InteractionHand hand,
        @NotNull net.minecraft.world.phys.BlockHitResult hitResult
    ) {
        if (isWiringTool(stack)) {
            return net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }

        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    /** {@return whether this is the wiring tool, whose clicks must always reach the tool} */
    protected static boolean isWiringTool(net.minecraft.world.item.ItemStack stack) {
        return stack.getItem() instanceof com.human.common.gameplay.item.WiringToolItem;
    }

    /**
     * Sneak + right-click a face to open or close its breaker, on every power machine. Sneak keeps a plain click free
     * for the machine's screen; the toggle is a topology change and goes through the queued split.
     */
    @Override
    protected @NotNull net.minecraft.world.InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull net.minecraft.world.entity.player.Player player,
        @NotNull net.minecraft.world.phys.BlockHitResult hitResult
    ) {
        if (!player.isShiftKeyDown()) {
            return super.useWithoutItem(state, level, pos, player, hitResult);
        }

        if (!(level.getBlockEntity(pos) instanceof PowerNodeBlockEntity node)) {
            return net.minecraft.world.InteractionResult.PASS;
        }

        var face = hitResult.getDirection();

        // A face that can never carry power has no breaker; hand the click back to the block's own interaction.
        if (!node.canConnectOn(face)) {
            return super.useWithoutItem(state, level, pos, player, hitResult);
        }

        if (!level.isClientSide) {
            var closed = !node.getPorts().isClosed(face);

            node.setPortClosed(face, closed);
            level.playSound(
                null,
                pos,
                closed ? net.minecraft.sounds.SoundEvents.LEVER_CLICK : net.minecraft.sounds.SoundEvents.LEVER_CLICK,
                net.minecraft.sounds.SoundSource.BLOCKS,
                0.6F,
                closed ? 0.6F : 1.2F
            );
            player.displayClientMessage(
                net.minecraft.network.chat.Component.translatable(
                    closed ? "message.avp_human.port_closed" : "message.avp_human.port_opened",
                    net.minecraft.network.chat.Component.translatable(
                        "message.avp_human.direction." + face.getSerializedName()
                    )
                ),
                true
            );
        }

        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static final Direction[] VALUES = Direction.values();

    public PowerNodeEntityBlock(Properties properties) {
        super(properties);
    }

    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public <U extends BlockEntity> BlockEntityTicker<U> getTicker(
        @NotNull Level level,
        @NotNull BlockState blockState,
        @NotNull BlockEntityType<U> blockEntityType
    ) {
        return level.isClientSide
            ? null
            : createTickerHelper(
                blockEntityType,
                (BlockEntityType<T>) blockEntityType,
                (lvl, pos, state, be) -> be.serverTick(lvl, pos, state)
            );
    }

    @Override
    protected void onPlace(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState oldState,
        boolean movedByPiston
    ) {
        super.onPlace(state, level, pos, oldState, movedByPiston);

        if (level.isClientSide) {
            return;
        }

        var manager = PowerSystem.get((ServerLevel) level);

        for (var direction : VALUES) {
            var neighbor = pos.relative(direction);

            // Ports decide, on both sides of the face, as in the grid walk: no joining through a closed breaker or a
            // face that cannot carry power.
            if (PowerGridExploreUtil.portsOpen(level, pos, direction) && PowerGridExploreUtil.isConnectable(level, neighbor)) {
                manager.union(pos, neighbor);
            }
        }
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        if (!level.isClientSide && state.getBlock() != newState.getBlock()) {
            // Queued, not rebuilt now: one explosion can remove hundreds of blocks in a single tick, and each
            // immediate rebuild walked the whole network up to six times.
            PowerSystem.get((ServerLevel) level).queueSplit(pos);
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
