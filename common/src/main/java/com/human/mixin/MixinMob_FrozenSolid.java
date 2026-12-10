package com.human.mixin;

import com.human.common.gameplay.freeze.FrozenSolid;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A mob frozen solid thinks nothing: its whole server AI step (goals, targets, navigation, BLib's GOAP) is skipped
 * while Frozen Solid is on it, and it resumes where it left off when it thaws. It can be leashed while frozen, hostiles
 * included. Damage it would still deal is refused by {@code MixinLivingEntity_FrozenAttacker}.
 */
@Mixin(Mob.class)
public abstract class MixinMob_FrozenSolid {

    /**
     * A frozen mob is silent: the ambient-sound countdown is held back so its random roll never comes up. Hurt and
     * death sounds still play.
     */
    @Inject(method = "baseTick", at = @At("HEAD"))
    private void avp_human$frozenSilent(CallbackInfo callback) {
        var self = (Mob) (Object) this;

        if (FrozenSolid.isFrozen(self)) {
            self.ambientSoundTime = -self.getAmbientSoundInterval();
        }
    }

    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void avp_human$frozenSolid(CallbackInfo callback) {
        var self = (Mob) (Object) this;

        if (FrozenSolid.isFrozen(self)) {
            // A creeper's fuse burns in its own tick, not its AI, so freezing puts the fuse out. (One lit with flint
            // and steel stays lit, as vanilla's rule is.)
            if (self instanceof net.minecraft.world.entity.monster.Creeper creeper && !creeper.isIgnited()) {
                creeper.setSwellDir(-1);
            }

            callback.cancel();
            return;
        }

        // Thawed: a hostile that was only on a lead because it was frozen breaks free and the lead drops. The cord and
        // the capture chain are made to hold hostiles, so they stay on.
        if (self.getTags().contains(FrozenSolid.FROZEN_LEASH_TAG)) {
            self.removeTag(FrozenSolid.FROZEN_LEASH_TAG);

            if (self.isLeashed() && !self.canBeLeashed()) {
                self.dropLeash(true, true);
            }
        }
    }

    /**
     * Lets a lead go on a frozen mob, hostiles included, so it can be dragged away (vanilla refuses leads on every
     * Enemy). Mob.canBeLeashed is the rule Leashable.canHaveALeashAttachedToIt asks, the one check Entity.interact
     * makes before tying a lead. An injection, not a merged override: a merged method is not renamed on Fabric, so the
     * old override was never called there. Mobs whose own class overrides canBeLeashed without calling up (villagers,
     * pandas, turtles, fish and squid, bats, wolves) get the same exception from MixinMob_FrozenLeashOverrides.
     */
    @Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
    private void avp_human$frozenCanBeLeashed(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> callback) {
        if (!FrozenSolid.isAskingVanillaLeashRule() && FrozenSolid.isFrozen((Mob) (Object) this)) {
            callback.setReturnValue(true);
        }
    }
}
