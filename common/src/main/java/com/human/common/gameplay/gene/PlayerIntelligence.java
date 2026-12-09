package com.human.common.gameplay.gene;

import com.human.common.model.GeneCarrier;
import net.minecraft.world.entity.player.Player;

/**
 * The player side of the Intelligence gene, scaled by the share of its cap (100) carried: up to
 * +{@value #GAIN_AT_CAP_PERCENT}% XP from orbs and up to -{@value #COST_CUT_AT_CAP_PERCENT}% XP cost for enchanting and
 * anvil work. Fractions round by chance so small costs are cut on average; the anvil cost is shown before paying, so it
 * rounds to nearest and never drops below 1. Server only; negative values do nothing.
 */
public final class PlayerIntelligence {

    public static final int GAIN_AT_CAP_PERCENT = 50;

    public static final int COST_CUT_AT_CAP_PERCENT = 30;

    private static final double CAP = 100.0D;

    private PlayerIntelligence() {}

    /** 0..1: the share of the cap this player carries. 0 on the client or without the gene. */
    public static double fraction(Player player) {
        if (player.level().isClientSide) {
            return 0.0D;
        }
        var value = ((GeneCarrier) player).getOrCreateGeneManager().getGeneContainer().getActiveGeneMap().getValue(Genes.INTELLIGENCE);
        return Math.clamp(value / CAP, 0.0D, 1.0D);
    }

    /** Experience points from orbs, raised. */
    public static int scaleGain(Player player, int amount) {
        var fraction = fraction(player);
        if (amount <= 0 || fraction <= 0.0D) {
            return amount;
        }
        return roundByChance(player, amount * (1.0D + fraction * GAIN_AT_CAP_PERCENT / 100.0D));
    }

    /** Levels paid at the enchanting table, lowered (can reach 0 on a 1-level enchant, by chance). */
    public static int cutEnchantCost(Player player, int levels) {
        var fraction = fraction(player);
        if (levels <= 0 || fraction <= 0.0D) {
            return levels;
        }
        return roundByChance(player, levels * (1.0D - fraction * COST_CUT_AT_CAP_PERCENT / 100.0D));
    }

    /** An anvil job's shown and paid cost, lowered; never below 1. */
    public static int cutAnvilCost(Player player, int levels) {
        var fraction = fraction(player);
        if (levels <= 1 || fraction <= 0.0D) {
            return levels;
        }
        return Math.max(1, (int) Math.round(levels * (1.0D - fraction * COST_CUT_AT_CAP_PERCENT / 100.0D)));
    }

    private static int roundByChance(Player player, double value) {
        var whole = (int) Math.floor(value);
        return player.getRandom().nextDouble() < value - whole ? whole + 1 : whole;
    }
}
