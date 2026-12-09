package com.human.mixin;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Everything a marine deals lands at {@value Marine#DAMAGE_VS_YAUTJA}x on a yautja and
 * {@value Marine#DAMAGE_VS_XENOS}x on any avp_alien creature. Applied at the top of {@code LivingEntity.hurt},
 * before armour and the alien caliber rules. Victims are matched by registry id, so neither sibling mod needs to
 * be installed.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_MarineDamageBonus {

    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true)
    private float avp_human$marineDamageBonus(float amount, DamageSource source, float original) {
        if (!(source.getEntity() instanceof Marine)) {
            return amount;
        }

        var key = BuiltInRegistries.ENTITY_TYPE.getKey(((LivingEntity) (Object) this).getType());
        var namespace = key.getNamespace();

        if ("avp_predator".equals(namespace) && key.getPath().contains("yautja")) {
            return amount * Marine.DAMAGE_VS_YAUTJA;
        }

        if ("avp_alien".equals(namespace)) {
            return amount * Marine.DAMAGE_VS_XENOS;
        }

        return amount;
    }
}
