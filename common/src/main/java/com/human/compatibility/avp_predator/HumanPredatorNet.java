package com.human.compatibility.avp_predator;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * avp_predator's capture net, seen from avp_human, without avp_predator required at runtime. The net disables a mob's
 * GOAP agent, and {@code Marine.tick} re-enables it every tick, so the marine ANDs its GUI count with the net state.
 * {@link #release} is the same call a sword or axe makes ({@code MixinMob_NetCutFree}), shared with the marine rescue.
 * Every avp_predator reference lives in {@link Compatibility}, which loads only after the mod check.
 */
public final class HumanPredatorNet {

    public static boolean isNetted(Entity entity) {
        if (!AVPPredator.MOD.isLoaded()) {
            return false;
        }

        return Compatibility.isNetted(entity);
    }

    /**
     * Whether the mob is bound in avp_predator's Veritanium Shackles, which switch the GOAP agent off like the net
     * does.
     */
    public static boolean isShackled(Entity entity) {
        if (!AVPPredator.MOD.isLoaded()) {
            return false;
        }

        return Compatibility.isShackled(entity);
    }

    /**
     * The client's view: whether avp_predator has told this game the entity is netted. Client only. Lets a netted mob's
     * net pose win over the frozen-solid pose.
     */
    public static boolean isNettedOnClient(Entity entity) {
        return AVPPredator.MOD.isLoaded() && ClientCompatibility.isNetted(entity);
    }

    private static final class ClientCompatibility {

        private static boolean isNetted(Entity entity) {
            return com.predator.client.net.ClientNetState.isNetted(entity.getId());
        }

        private ClientCompatibility() {
            throw new UnsupportedOperationException();
        }
    }

    /** Frees a netted or captured creature. A no-op without avp_predator, or for a creature that is not netted. */
    public static void release(LivingEntity livingEntity) {
        if (!AVPPredator.MOD.isLoaded()) {
            return;
        }

        Compatibility.release(livingEntity);
    }

    private static final class Compatibility {

        private static boolean isNetted(Entity entity) {
            return com.predator.common.gameplay.net.PredatorNet.isNetted(entity);
        }

        private static boolean isShackled(Entity entity) {
            return com.predator.common.gameplay.shackle.Shackles.isShackled(entity);
        }

        private static void release(LivingEntity livingEntity) {
            if (com.predator.common.gameplay.net.PredatorNet.isNetted(livingEntity)) {
                com.predator.common.gameplay.net.PredatorNet.release(livingEntity);
            }
        }

        private Compatibility() {
            throw new UnsupportedOperationException();
        }
    }

    private HumanPredatorNet() {
        throw new UnsupportedOperationException();
    }
}
