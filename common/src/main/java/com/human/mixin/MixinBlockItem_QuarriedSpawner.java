package com.human.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PRESERVE SPAWNERS: vanilla only lets operators place a spawner with block-entity data, so a quarried spawner would go
 * down empty in survival. This lets the data through only for spawners the quarry marked ({@link #QUARRIED}); any other
 * spawner with data still needs an operator.
 */
@Mixin(BlockItem.class)
public class MixinBlockItem_QuarriedSpawner {

    /** The custom-data flag the quarry puts on a spawner it dug up. */
    @org.spongepowered.asm.mixin.Unique
    private static final String QUARRIED = "avp_human_quarried";

    @Inject(
        method = "updateCustomBlockEntityTag(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At("HEAD"), cancellable = true
    )
    private static void avp_human$quarriedSpawner(
        Level level,
        @Nullable Player player,
        BlockPos pos,
        ItemStack stack,
        CallbackInfoReturnable<Boolean> callback
    ) {
        if (level.isClientSide || level.getServer() == null) {
            return;
        }

        var marker = stack.get(DataComponents.CUSTOM_DATA);
        var data = stack.get(DataComponents.BLOCK_ENTITY_DATA);

        if (marker == null || data == null || !marker.copyTag().getBoolean(QUARRIED)) {
            return;
        }

        if (level.getBlockEntity(pos) instanceof SpawnerBlockEntity spawner) {
            callback.setReturnValue(data.loadInto(spawner, level.registryAccess()));
        }
    }
}
