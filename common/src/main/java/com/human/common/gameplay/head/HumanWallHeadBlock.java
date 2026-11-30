package com.human.common.gameplay.head;

import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.HumanHeads;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Nov 29 - a human head on a wall. Shapes and placement are vanilla's WallSkullBlock's. It drops and names itself as
 * the floor head (dropsLike, and the floor block's name), like vanilla's wall heads.
 */
public class HumanWallHeadBlock extends BaseEntityBlock {

    public static final MapCodec<HumanWallHeadBlock> CODEC = simpleCodec(HumanWallHeadBlock::new);

    /** The way the face looks: away from the wall it hangs on. */
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final Map<Direction, VoxelShape> SHAPES = Map.of(
        Direction.NORTH,
        Block.box(4.0D, 4.0D, 8.0D, 12.0D, 12.0D, 16.0D),
        Direction.SOUTH,
        Block.box(4.0D, 4.0D, 0.0D, 12.0D, 12.0D, 8.0D),
        Direction.EAST,
        Block.box(0.0D, 4.0D, 4.0D, 8.0D, 12.0D, 12.0D),
        Direction.WEST,
        Block.box(8.0D, 4.0D, 4.0D, 16.0D, 12.0D, 12.0D)
    );

    public HumanWallHeadBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @NotNull String getDescriptionId() {
        return HumanHeads.HUMAN_HEAD.get().getDescriptionId();
    }

    @Override
    public BlockState getStateForPlacement(@NotNull BlockPlaceContext context) {
        // As vanilla's WallSkullBlock: the first horizontal look direction names the wall.
        for (var direction : context.getNearestLookingDirections()) {
            if (direction.getAxis().isHorizontal()) {
                return defaultBlockState().setValue(FACING, direction.getOpposite());
            }
        }

        return null;
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected @NotNull VoxelShape getShape(
        @NotNull BlockState state,
        @NotNull BlockGetter level,
        @NotNull BlockPos pos,
        @NotNull CollisionContext context
    ) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected @NotNull RenderShape getRenderShape(@NotNull BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new HumanHeadBlockEntity(pos, state);
    }

    @Override
    public @NotNull ItemStack getCloneItemStack(@NotNull LevelReader level, @NotNull BlockPos pos, @NotNull BlockState state) {
        // Picking the head keeps its look.
        var stack = new ItemStack(HumanHeads.HUMAN_HEAD_ITEM.get());

        if (level.getBlockEntity(pos) instanceof HumanHeadBlockEntity head) {
            stack.set(HumanDataComponents.HUMAN_HEAD_LOOK.get(), head.look());
        }

        return stack;
    }
}
