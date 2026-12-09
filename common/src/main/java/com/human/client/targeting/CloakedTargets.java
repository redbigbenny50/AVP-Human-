package com.human.client.targeting;

import net.minecraft.world.entity.LivingEntity;

import java.lang.reflect.Method;

/**
 * Asks avp_predator whether an entity is cloaked, by reflection: avp_predator is an optional compile-only dependency,
 * so a direct call would throw NoClassDefFoundError without it. The lookup is resolved once and cached, failure too.
 */
public final class CloakedTargets {

    private static final String CLASS_NAME = "com.predator.client.cloak.PredatorCloakClientState";

    private static boolean resolved;

    private static Method isCloakedMethod;

    /**
     * Cloaked targets (and vanilla-invisible ones) are not contacts: the tracker must not box a cloaked predator.
     */
    public static boolean isCloaked(LivingEntity entity) {
        if (entity.isInvisible()) {
            return true;
        }

        var method = resolve();

        if (method == null) {
            return false;
        }

        try {
            return (boolean) method.invoke(null, entity);
        } catch (Exception exception) {
            // A predator build that changed the method is not worth a crash - treat it as "not cloaked".
            return false;
        }
    }

    private static synchronized Method resolve() {
        if (resolved) {
            return isCloakedMethod;
        }

        resolved = true;

        try {
            isCloakedMethod = Class.forName(CLASS_NAME).getMethod("isCloaked", LivingEntity.class);
        } catch (Throwable throwable) {
            // avp_predator simply is not installed. Expected, and not an error.
            isCloakedMethod = null;
        }

        return isCloakedMethod;
    }

    private CloakedTargets() {
        throw new UnsupportedOperationException();
    }
}
