package com.human.mixin.client;

import com.human.client.CosmeticFabricColors;
import net.minecraft.client.color.block.BlockColors;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Puts the dyed cosmetic fabric colour in vanilla's colour table as it is built (see {@link CosmeticFabricColors}). On
 * NeoForge the holders may not be bound yet here, so {@link CosmeticFabricColors#register} does nothing until they are,
 * and joining a world ({@link MixinClientLevel_CosmeticFabric}) registers it instead.
 */
@Mixin(BlockColors.class)
public class MixinBlockColors_CosmeticFabric {

    @Inject(method = "createDefault", at = @At("RETURN"))
    private static void avp_human$registerCosmeticFabric(CallbackInfoReturnable<BlockColors> callbackInfo) {
        CosmeticFabricColors.register(callbackInfo.getReturnValue());
    }
}
