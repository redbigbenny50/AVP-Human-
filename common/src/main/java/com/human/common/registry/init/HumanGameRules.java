package com.human.common.registry.init;

import com.blib.internal.mixin.MixinGameRulesAccessor;
import com.blib.internal.mixin.MixinGameRulesBooleanValueAccessor;
import net.minecraft.world.level.GameRules;

/**
 * avp_human's game rules. Registered through BLib's game-rule accessor, the same way BLib registers its own, so no
 * loader-specific code is needed.
 */
public final class HumanGameRules {

    /**
     * Oct 5 - performance programme, stage 2. {@code true}: a marine looks for targets nearest-first, stops after a
     * few, and reuses the answer for a quarter of a second (see MarineTargetScan). {@code false}: the old scan - every
     * living thing within 40 blocks, sight-checked every tick. Takes effect on the next tick.
     */
    public static final GameRules.Key<GameRules.BooleanValue> MARINE_TARGET_SCAN_CAP = MixinGameRulesAccessor
        .blib$register(
            "humanMarineTargetScanCap",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * Oct 5 - Stage 2: marines far from every player think less often (MarineAiLod). Off = every marine thinks every
     * tick, as before.
     */
    public static final GameRules.Key<GameRules.BooleanValue> MARINE_AI_LOD = MixinGameRulesAccessor
        .blib$register(
            "humanMarineAiLod",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * [stated] Oct 25 - genetics guard 1. {@code true}: bonus-embryo extra babies are not born while 60 or more of the
     * same animal live within 32 blocks. {@code false}: no cap.
     */
    public static final GameRules.Key<GameRules.BooleanValue> BONUS_EMBRYO_CROWD_CAP = MixinGameRulesAccessor
        .blib$register(
            "humanBonusEmbryoCrowdCap",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * [stated] Oct 30: players can inject themselves - a temporary 3-day infusion (see PlayerGeneInfusion). ON by
     * default; off, a self-injection is refused with a message and nothing is used up. Read at each injection.
     */
    public static final GameRules.Key<GameRules.BooleanValue> PLAYER_GENE_INJECTION = MixinGameRulesAccessor
        .blib$register(
            "humanPlayerGeneInjection",
            GameRules.Category.PLAYER,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * [stated] Nov 4: "a gamerule called radioactiveitems, on by default; it turns off radiation from items but not
     * from attacks or environment." Then: "make placed radioactive blocks also not give off radiation with the rule -
     * only player-placed blocks stop (natural ore and nuke trinitite still radiate)." {@code true}: as before.
     * {@code false}: carried items give no radiation (MixinItem_GiveRads, the only item route), and neither do
     * player-placed radioactive blocks (RadiatedBlock.isSilenced: uranium and autunite blocks always, autunite ore and
     * trinitite where a player placed them). Untouched: natural autunite ore, nuke trinitite, nuke fallout, irradiated
     * resin, and acid, vapour, grenade and irradiated-xenomorph attacks. Exposure already built up decays as normal.
     * Read every tick, so it takes effect at once. Named as asked rather than with the "human" prefix used above.
     */
    public static final GameRules.Key<GameRules.BooleanValue> RADIOACTIVE_ITEMS = MixinGameRulesAccessor
        .blib$register(
            "radioactiveItems",
            GameRules.Category.PLAYER,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    private HumanGameRules() {
        throw new UnsupportedOperationException();
    }

    /** Loads the class, which registers the rules. Must run during mod initialisation, before any world loads. */
    public static void initialize() {
        // Static registration happens on class load.
    }
}
