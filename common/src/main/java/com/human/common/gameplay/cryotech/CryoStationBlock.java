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
 * The Cryo Station ([stated] Dec 2) - the Cryotech colonist's job site. A white lab cabinet with a frosted freezer
 * door, its work surface exactly one block high, with a cryo flask, a Cryogel tray and a frost nozzle on top (all under
 * 8px, so the block above stays free). Faces the player when placed.
 * <p>
 * Using it opens the station screen ({@link CryoStationMenu}): three tabs - Cryofluid, Cryogel and Frost Coating. No
 * power, and [stated] "It cant be automated so the trade off is no automation": like the Geneticist Station it keeps
 * nothing and has no block entity, so hoppers and pipes have nothing to reach; whatever is in its slots goes back to
 * the player when the screen closes.
 * </p>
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
