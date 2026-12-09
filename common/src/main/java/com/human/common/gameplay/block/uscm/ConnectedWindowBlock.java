package com.human.common.gameplay.block.uscm;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.NotNull;

/**
 * The USCM window: connected glass. Each block stores which of its six neighbours is also this window; the blockstate
 * picks one of 16 textures per face from its four in-plane neighbours, so the steel frame only shows on outside edges.
 * Faces between windows are culled by {@link TransparentBlock}. Joins only to itself. No tick or block entity: the
 * flags change only in {@link #updateShape}.
 */
public class ConnectedWindowBlock extends TransparentBlock {

    public static final MapCodec<ConnectedWindowBlock> CODEC = simpleCodec(ConnectedWindowBlock::new);

    public ConnectedWindowBlock(BlockBehaviour.Properties properties) {
        super(properties);

        var state = stateDefinition.any();

        for (var property : PipeBlock.PROPERTY_BY_DIRECTION.values()) {
            state = state.setValue(property, false);
        }

        registerDefaultState(state);
    }

    @Override
    protected @NotNull MapCodec<? extends TransparentBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        PipeBlock.PROPERTY_BY_DIRECTION.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = defaultBlockState();

        for (var direction : Direction.values()) {
            state = state.setValue(property(direction), level.getBlockState(pos.relative(direction)).is(this));
        }

        return state;
    }

    @Override
    protected @NotNull BlockState updateShape(
        @NotNull BlockState state,
        @NotNull Direction direction,
        @NotNull BlockState neighborState,
        @NotNull LevelAccessor level,
        @NotNull BlockPos pos,
        @NotNull BlockPos neighborPos
    ) {
        return state.setValue(property(direction), neighborState.is(this));
    }

    @Override
    protected @NotNull BlockState rotate(@NotNull BlockState state, @NotNull Rotation rotation) {
        var rotated = state;

        for (var direction : Direction.Plane.HORIZONTAL) {
            rotated = rotated.setValue(property(rotation.rotate(direction)), state.getValue(property(direction)));
        }

        return rotated;
    }

    @Override
    protected @NotNull BlockState mirror(@NotNull BlockState state, @NotNull Mirror mirror) {
        var mirrored = state;

        for (var direction : Direction.Plane.HORIZONTAL) {
            mirrored = mirrored.setValue(property(mirror.mirror(direction)), state.getValue(property(direction)));
        }

        return mirrored;
    }

    private static BooleanProperty property(Direction direction) {
        return PipeBlock.PROPERTY_BY_DIRECTION.get(direction);
    }
}
