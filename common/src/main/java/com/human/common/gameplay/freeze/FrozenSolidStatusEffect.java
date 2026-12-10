package com.human.common.gameplay.freeze;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.NotNull;

/**
 * Frozen solid (see {@link FrozenSolid}). Each tick: no sideways motion unless a lead, capture cord or capture chain is
 * pulling it (it still falls), and fire thaws it. Returning false from the tick removes a 1.21 effect.
 */
public class FrozenSolidStatusEffect extends MobEffect {

    private static final int ICE_BLUE = 0x9FE6FF;

    public FrozenSolidStatusEffect() {
        super(MobEffectCategory.HARMFUL, ICE_BLUE);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        if (entity.isOnFire()) {
            entity.setTicksFrozen(0);
            return false;
        }

        // Pinned only when nothing pulls it: leads and capture cords/chains drag by adding motion, so pinning every
        // tick would cancel them. Its AI stays stopped (MixinMob_FrozenSolid).
        if (!FrozenSolid.isTethered(entity)) {
            var motion = entity.getDeltaMovement();
            entity.setDeltaMovement(0.0, Math.min(0.0, motion.y), 0.0);
        }

        // A hostile on a lead only because it is frozen: remembered, so the lead lets go when it thaws.
        if (entity instanceof net.minecraft.world.entity.Mob mob && mob.isLeashed() && !FrozenSolid.vanillaCanBeLeashed(mob)) {
            mob.addTag(FrozenSolid.FROZEN_LEASH_TAG);
        }

        FrozenSolid.track(entity);

        return true;
    }
}
