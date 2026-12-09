package com.human.mixin.client;

import com.human.client.CosmeticFabricColors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * On joining a world, registers the dyed cosmetic fabric tint if the colour table was built before the blocks existed
 * (see {@link CosmeticFabricColors}). No chunk is meshed yet, so the tint is there for the first frame.
 */
@Mixin(ClientLevel.class)
public class MixinClientLevel_CosmeticFabric {

    @Inject(method = "<init>", at = @At("RETURN"))
    private void avp_human$registerCosmeticFabric(CallbackInfo callbackInfo) {
        CosmeticFabricColors.register(Minecraft.getInstance().getBlockColors());
    }
}
