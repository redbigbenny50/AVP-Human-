package com.human.mixin;

import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gigeresque facehuggers ignore hosts wearing a helmet in {@link HumanItemTags#FACEHUGGER_PROOF_HELMETS} (the APE suit
 * mask). {@code GigEntityUtils.faceHuggerTest} is the one place Gigeresque decides this, so its yes becomes a no here.
 * {@code @Pseudo} because Gigeresque is optional; targeted by name with remap off since the method is Gigeresque's own.
 * The other AVP mods hook the same method for their own masks.
 */
@Pseudo
@Mixin(targets = "mods.cybercat.gigeresque.common.util.GigEntityUtils", remap = false)
public abstract class MixinGigEntityUtils_FacehuggerProofMask {

    @Inject(method = "faceHuggerTest", at = @At("RETURN"), cancellable = true, remap = false)
    private static void avp_human$ignoreMaskedHost(LivingEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && target.getItemBySlot(EquipmentSlot.HEAD).is(HumanItemTags.FACEHUGGER_PROOF_HELMETS)) {
            cir.setReturnValue(false);
        }
    }
}
