package com.human.mixin.client;

import com.human.client.input.DaggerInputHandler;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Routes the mouse buttons for daggers. Kept apart from the gun controls mixin so changes to one never risk the
 * other.
 */
@Mixin(Minecraft.class)
public class MixinMinecraft_DaggerControls {

    /** Duel wield mode: every other left click is spent by the off hand. */
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void avp_human$alternateDaggerAttack(CallbackInfoReturnable<Boolean> callbackInfo) {
        if (DaggerInputHandler.tryTakeAttackWithOffHand((Minecraft) (Object) this)) {
            callbackInfo.setReturnValue(true);
        }
    }

    /** The off-hand stab. Cancelled at HEAD so vanilla never places a block or eats with the main hand's item. */
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void avp_human$stabWithOffHandDagger(CallbackInfo callbackInfo) {
        if (DaggerInputHandler.tryStabWithOffHand((Minecraft) (Object) this)) {
            callbackInfo.cancel();
        }
    }
}
