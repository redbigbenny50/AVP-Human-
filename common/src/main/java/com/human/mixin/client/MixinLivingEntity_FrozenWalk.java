package com.human.mixin.client;

import com.human.client.freeze.FrozenSolidClient;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Frozen mobs don't walk while dragged on a chain, cord or lead. BLib mobs are already held in their frozen pose; this
 * covers vanilla-model mobs, whose leg swing comes from {@code updateWalkAnimation}. Client only, purely visual.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_FrozenWalk {

    /**
     * Runs the update as if the mob had not moved, so the stride winds down and the legs settle. Don't cancel the
     * update instead: that freezes the stride speed above zero and the legs shake every frame.
     */
    @ModifyVariable(method = "updateWalkAnimation", at = @At("HEAD"), argsOnly = true)
    private float avp_human$frozenDoesNotWalk(float distance) {
        var self = (LivingEntity) (Object) this;

        // A netted mob keeps whatever posing the net gives it; the net pose takes priority.
        if (
            self.level().isClientSide()
                && FrozenSolidClient.isFrozen(self)
                && !com.human.compatibility.avp_predator.HumanPredatorNet.isNettedOnClient(self)
        ) {
            return 0.0F;
        }

        return distance;
    }
}
