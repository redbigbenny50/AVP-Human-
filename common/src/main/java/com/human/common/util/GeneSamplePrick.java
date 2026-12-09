package com.human.common.util;

import com.human.mixin.MixinLivingEntity_HurtSoundInvoker;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/**
 * The "ouch" of a syringe or gene reader sample: the red hurt flash and the hurt sound, with no damage and no hurt
 * counted. A real {@code hurt} call fires every damage hook, sets the attacker and angers mobs (a downed queen even took
 * it as the finishing blow), so this sends only {@code ClientboundDamageEventPacket} and plays the sound from the server,
 * since vanilla's client-side event does not play it for other players.
 */
public final class GeneSamplePrick {

    private GeneSamplePrick() {
        throw new UnsupportedOperationException();
    }

    public static void prick(LivingEntity target) {
        if (!(target.level() instanceof ServerLevel serverLevel) || !target.isAlive()) {
            return;
        }

        var source = target.damageSources().generic();
        serverLevel.broadcastDamageEvent(target, source);
        ((MixinLivingEntity_HurtSoundInvoker) target).avp_human$playHurtSound(source);
    }
}
