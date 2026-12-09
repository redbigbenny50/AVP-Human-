package com.human.mixin;

import com.human.common.gameplay.item.WiringToolItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Holding a wiring tool, a click wires the block (or says why not) instead of opening its screen. Vanilla asks the block
 * first (useItemOn, then useWithoutItem) and the item last, so any block with a screen opened before the tool was
 * asked. Returning SKIP_DEFAULT_BLOCK_INTERACTION sends the click straight to WiringToolItem.useOn on both sides.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class MixinBlockStateBase_WiringToolFirst {

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void avp_human$wiringToolFirst(
        ItemStack stack,
        Level level,
        Player player,
        InteractionHand hand,
        BlockHitResult hitResult,
        CallbackInfoReturnable<ItemInteractionResult> callbackInfo
    ) {
        if (stack.getItem() instanceof WiringToolItem) {
            callbackInfo.setReturnValue(ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION);
        }
    }
}
