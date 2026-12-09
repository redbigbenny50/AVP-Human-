package com.human.common.gameplay.cryotech;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * The Cryo Station, the Cryotech colonist's job site: a lab cabinet with a one-block work surface and props under 8px.
 * Opens the station screen ({@link CryoStationMenu}) with Cryofluid, Cryogel and Frost Coating tabs. No power and no
 * block entity, so it can't be automated; items in its slots go back to the player when the screen closes.
 */
public class CryoStationBlock extends HorizontalDirectionalBlock {

    public static final MapCodec<CryoStationBlock> CODEC = simpleCodec(CryoStationBlock::new);

    private static final Component TITLE = Component.translatable("container.avp_human.cryo_station");

    public CryoStationBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected @NotNull MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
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
    protected @NotNull InteractionResult useWithoutItem(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Player player,
        @NotNull BlockHitResult hit
    ) {
        if (!level.isClientSide) {
            player.openMenu(
                new SimpleMenuProvider(
                    (id, inventory, opener) -> new CryoStationMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                    TITLE
                )
            );
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
