package com.human.mixin.client;

import com.blib.internal.client.territory.BLibClaimHud;
import com.human.common.gameplay.item.gun.targeting.SmartTargeting;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps BLib's territory claim readout off the screen while a smart optic is up. The claim text is an action-bar
 * message, so the tick that sends it is cancelled; that is safe since it rebuilds from the current chunk each time. A
 * message already on screen still finishes fading.
 */
@Mixin(BLibClaimHud.class)
public class MixinBLibClaimHud_HideForSmartHud {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, remap = false)
    private static void avp_human$suppressWhileSmartHudActive(CallbackInfo callbackInfo) {
        var player = Minecraft.getInstance().player;

        if (player != null && SmartTargeting.hasTracker(player.getMainHandItem())) {
            callbackInfo.cancel();
        }
    }
}
