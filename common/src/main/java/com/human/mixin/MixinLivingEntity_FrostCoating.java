package com.human.mixin;

import com.human.common.gameplay.cryotech.FrostCoating;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A Frost Coated weapon does 1.5x damage to mobs weak to cold. Applied at the top of {@code LivingEntity.hurt}, before
 * armour and the alien caliber rules, so those scale the bigger hit. The chill and wear come after the hit
 * ({@code MixinLivingEntity_FrozenAttacker}). See {@link FrostCoating}.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_FrostCoating {

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float avp_human$frostCoatingBonus(float amount, DamageSource source, float original) {
        return FrostCoating.modifyDamage((LivingEntity) (Object) this, source, amount);
    }
}
