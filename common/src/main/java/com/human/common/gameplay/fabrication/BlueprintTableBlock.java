package com.human.common.gameplay.fabrication;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

/**
 * The blueprint table, also the commissary villager's job site. Needs no power and stores nothing: like a stonecutter,
 * its slots go back to the player when the screen closes.
 */
public class BlueprintTableBlock extends Block {

    private static final Component TITLE = Component.translatable("container.avp_human.blueprint_table");

    public BlueprintTableBlock(Properties properties) {
        super(properties);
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
                    (id, inventory, opener) -> new BlueprintTableMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                    TITLE
                )
            );
        }

        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
