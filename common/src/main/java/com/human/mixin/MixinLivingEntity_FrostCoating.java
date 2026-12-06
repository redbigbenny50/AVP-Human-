package com.human.mixin;

import com.human.common.gameplay.cryotech.FrostCoating;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * [stated] Dec 2 - a Frost Coated weapon "does 1.5x additional damage to mobs weak to cold". Applied at the top of
 * {@code LivingEntity.hurt}, before armour and the alien caliber rules, the same place as the marine's bonus - so those
 * still scale the bigger hit as they scaled the old one. The chill, the freeze and the wear come after the hit lands
 * ({@code MixinLivingEntity_FrozenAttacker}). See {@link FrostCoating}.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_FrostCoating {

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float avp_human$frostCoatingBonus(float amount, DamageSource source, float original) {
        return FrostCoating.modifyDamage((LivingEntity) (Object) this, source, amount);
    }
}
