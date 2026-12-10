package com.human.common.util;

import com.human.common.gameplay.gene.Gene;
import com.human.common.gameplay.gene.GeneOperationType;
import com.human.common.gameplay.gene.Genes;
import com.human.common.model.GeneCarrier;
import net.minecraft.world.entity.Entity;

/**
 * Resistance genes at 100% make a mob immune, exactly like a naturally immune one (below that they only cut damage, see
 * GeneResistanceHurtUtil). Cold: never freezes (CryoFreezing.isImmune, LivingEntity.canFreeze). Fire: fire-immune like
 * a blaze (Entity.fireImmune). Acid: untouched by acid liquid and vapor (AcidEffects, VaporEffects). "100%" means the
 * gene's reduction reaches 1.
 */
public final class GeneImmunity {

    /** A hair under 1, so a value that adds up to 100% through rounding still counts. */
    private static final double FULL = 1.0D - 1.0E-6D;

    private GeneImmunity() {}

    public static boolean coldImmune(Entity entity) {
        return full(entity, Genes.COLD_RESISTANCE);
    }

    public static boolean fireImmune(Entity entity) {
        return full(entity, Genes.FIRE_RESISTANCE);
    }

    public static boolean acidImmune(Entity entity) {
        return full(entity, Genes.ACID_RESISTANCE);
    }

    /** Never takes radiation or radiation sickness. */
    public static boolean radiationImmune(Entity entity) {
        return full(entity, Genes.RADIATION_RESISTANCE);
    }

    /** Never poisoned or withered. */
    public static boolean toxinImmune(Entity entity) {
        return full(entity, Genes.TOXIN_RESISTANCE);
    }

    private static boolean full(Entity entity, Gene gene) {
        if (!(entity instanceof GeneCarrier carrier)) {
            return false;
        }

        var genes = carrier.getOrCreateGeneManager().getGeneContainer().getActiveGeneMap();

        // Most mobs carry no genes; this runs from fireImmune and canFreeze many times a tick, so skip the lookup.
        if (genes.isEmpty()) {
            return false;
        }

        return genes.getValue(gene, GeneOperationType.MULTIPLICATIVE) >= FULL;
    }
}
