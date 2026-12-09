package com.human.mixin;

import com.human.common.gameplay.freeze.FrozenSolid;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A mob frozen solid deals no damage. Its AI step is already off ({@code MixinMob_FrozenSolid}), but some attacks run
 * from the creature's own tick (avp_alien's attack executors), so any hit whose causing entity is frozen is refused
 * here. Covers melee, projectiles and explosions from every mod with no dependency. One effect lookup per hit.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_FrozenAttacker {

    /**
     * A frozen mob that takes a real hit or heavy fall breaks out of the ice ({@link FrozenSolid#onHurt}). Only when
     * the damage landed, so blocked hits and invulnerability frames do not count.
     */
    @Inject(method = "hurt", at = @At("RETURN"))
    private void avp_human$hitBreaksIce(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Boolean.TRUE.equals(cir.getReturnValue())) {
            FrozenSolid.onHurt((LivingEntity) (Object) this, source, amount);
            // A Frost Coated blow: chill, freeze and wear. After the ice check, so a mob this hit freezes is not broken
            // straight
            // back out by it.
            com.human.common.gameplay.cryotech.FrostCoating.afterHit((LivingEntity) (Object) this, source);
        }
    }

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void avp_human$frozenAttackerDealsNothing(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (source.getEntity() instanceof LivingEntity attacker && attacker != (Object) this && FrozenSolid.isFrozen(attacker)) {
            cir.setReturnValue(false);
            return;
        }

        // A mob frozen solid takes no more cold damage (cryofluid, cryo vapor, vanilla freezing, the freeze grenade),
        // so a
        // frozen specimen can sit in the fog and be collected alive. Other damage still hurts and can break it out.
        if (FrozenSolid.isColdDamage(source) && FrozenSolid.isFrozen((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }
}
