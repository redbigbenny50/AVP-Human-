package com.human.common.gameplay.gene;

import com.human.common.model.GeneCarrier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * The mob side of the Intelligence gene: a mob drops up to +{@value #DROP_AT_CAP_PERCENT}% experience at the gene's cap
 * (100), in proportion to its value. Fractions round up by chance; negative values do nothing. Players are left out
 * (their death drop is vanilla's); this stacks with {@link PlayerIntelligence}'s bonus on orb pickup.
 */
public final class MobIntelligence {

    public static final int DROP_AT_CAP_PERCENT = 50;

    private static final double CAP = 100.0D;

    private MobIntelligence() {}

    /** The experience this mob drops, raised by its Intelligence. Server only (genes are server data). */
    public static int scaleDrop(LivingEntity mob, int amount) {
        if (amount <= 0 || mob instanceof Player || mob.level().isClientSide || !(mob instanceof GeneCarrier carrier)) {
            return amount;
        }
        var value = carrier.getOrCreateGeneManager().getGeneContainer().getActiveGeneMap().getValue(Genes.INTELLIGENCE);
        var fraction = Math.clamp(value / CAP, 0.0D, 1.0D);
        if (fraction <= 0.0D) {
            return amount;
        }
        var raised = amount * (1.0D + fraction * DROP_AT_CAP_PERCENT / 100.0D);
        var whole = (int) Math.floor(raised);
        return mob.getRandom().nextDouble() < raised - whole ? whole + 1 : whole;
    }
}
