package com.human.mixin;

import com.human.common.model.RadiationExposure;
import com.human.common.registry.init.HumanMobEffects;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class MixinItem_RemoveRads {

    @Inject(method = "finishUsingItem", at = @At("HEAD"))
    private void removeRadiationEffectWhenUsingGoldenApple(
        ItemStack stack,
        Level level,
        LivingEntity livingEntity,
        CallbackInfoReturnable<ItemStack> cir
    ) {
        if (!stack.is(HumanItemTags.RADIATION_CURE_ITEMS)) {
            return;
        }

        // Clear the accumulated exposure, not just the effect, which is only a readout of the counter and would come
        // back next tick.
        ((RadiationExposure) livingEntity).avp_human$setRadiationExposure(0);

        if (livingEntity.hasEffect(HumanMobEffects.getRadiationHolder())) {
            livingEntity.removeEffect(HumanMobEffects.getRadiationHolder());
        }
    }

}
