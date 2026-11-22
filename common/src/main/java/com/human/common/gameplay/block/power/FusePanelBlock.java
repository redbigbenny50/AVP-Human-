package com.human.common.gameplay.block.power;

import com.human.common.gameplay.power.fuse.FusePanelBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The fuse panel block. [stated] Sep 30: a plain block, no animations; his four face textures. The front faces the
 * player who placed it; the main cable goes into the BACK. Right-click opens its screen; sneak-right-clicking the back
 * toggles its breaker, as on every power block. See {@link FusePanelBlockEntity}.
 */
public class FusePanelBlock extends PowerNodeEntityBlock<FusePanelBlockEntity> {

    public static final MapCodec<FusePanelBlock> CODEC = simpleCodec(FusePanelBlock::new);

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    public FusePanelBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected @NotNull BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hitResult
    ) {
        if (player.isShiftKeyDown()) {
            return super.useWithoutItem(state, level, pos, player, hitResult);
        }

        if (!level.isClientSide && level.getBlockEntity(pos) instanceof FusePanelBlockEntity panel) {
            player.openMenu(panel);
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Creative mode skips the loot table; a panel holding cards still drops with them, like a shulker box. */
    @Override
    public @NotNull BlockState playerWillDestroy(
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState state,
        @NotNull Player player
    ) {
        if (
            !level.isClientSide && player.isCreative() && level.getBlockEntity(pos) instanceof FusePanelBlockEntity panel
                && !panel.getUpgrades().isEmpty()
        ) {
            var stack = new net.minecraft.world.item.ItemStack(this);

            stack.applyComponents(panel.collectComponents());

            var drop = new net.minecraft.world.entity.item.ItemEntity(
                level,
                pos.getX() + 0.5D,
                pos.getY() + 0.5D,
                pos.getZ() + 0.5D,
                stack
            );

            drop.setDefaultPickUpDelay();
            level.addFreshEntity(drop);
        }

        return super.playerWillDestroy(level, pos, state, player);
    }

    /** The cards a carried panel holds. */
    @Override
    public void appendHoverText(
        @NotNull net.minecraft.world.item.ItemStack stack,
        net.minecraft.world.item.Item.@NotNull TooltipContext context,
        @NotNull java.util.List<net.minecraft.network.chat.Component> lines,
        @NotNull net.minecraft.world.item.TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, lines, flag);
        com.human.common.gameplay.machine.MachineContentsTooltip.append(stack, lines);
    }

    @Override
    protected void onRemove(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull BlockState newState,
        boolean movedByPiston
    ) {
        // ⚠ Only when the BLOCK goes - turning it keeps the bindings.
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FusePanelBlockEntity panel) {
            if (!level.isClientSide) {
                panel.releaseAll();
            }

            // [stated] Nov 16 - the cards no longer spill: they ride on the dropped panel (its loot table copies them).
        }

        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new FusePanelBlockEntity(pos, state);
    }
}
