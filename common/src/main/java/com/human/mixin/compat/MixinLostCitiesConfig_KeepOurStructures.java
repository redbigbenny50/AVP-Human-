package com.human.mixin.compat;

import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lost Cities compat: adds every avp_human structure to Lost Cities' "avoidStructures" list, so cities give way (no
 * buildings or flattening) instead of burying our outposts and camps, without touching anyone's config.
 * <p>
 * {@code @Pseudo} with the class named as a string, so Lost Cities is never needed to build or run, and
 * {@code require = 0} so a version that renamed these methods is left alone instead of crashing.
 */
@Pseudo
@Mixin(targets = "mcjty.lostcities.setup.Config", remap = false)
public abstract class MixinLostCitiesConfig_KeepOurStructures {

    private static final String OUR_NAMESPACE = "avp_human";

    @Inject(method = "isAvoidedStructure", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void avp_human$avoidOurStructures(ResourceLocation id, CallbackInfoReturnable<Boolean> cir) {
        if (id != null && OUR_NAMESPACE.equals(id.getNamespace())) {
            cir.setReturnValue(true);
        }
    }

    /** Lost Cities skips the whole check when its list is empty; ours are always on it. */
    @Inject(method = "hasAvoidedStructures", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void avp_human$alwaysCheck(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }
}
