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
     * {@code true}: a marine looks for targets nearest-first, stops after a few, and reuses the answer for a quarter of
     * a second (see MarineTargetScan). {@code false}: the full scan with sight checks every tick.
     */
    public static final GameRules.Key<GameRules.BooleanValue> MARINE_TARGET_SCAN_CAP = MixinGameRulesAccessor
        .blib$register(
            "humanMarineTargetScanCap",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /** Marines far from every player think less often (MarineAiLod). Off: every marine thinks every tick. */
    public static final GameRules.Key<GameRules.BooleanValue> MARINE_AI_LOD = MixinGameRulesAccessor
        .blib$register(
            "humanMarineAiLod",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * {@code true}: bonus-embryo extra babies are not born while 60 or more of the same animal live within 32 blocks.
     * {@code false}: no cap.
     */
    public static final GameRules.Key<GameRules.BooleanValue> BONUS_EMBRYO_CROWD_CAP = MixinGameRulesAccessor
        .blib$register(
            "humanBonusEmbryoCrowdCap",
            GameRules.Category.MOBS,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * Whether players can inject themselves (a temporary 3-day infusion, see PlayerGeneInfusion). Off, a self-injection
     * is refused with a message and nothing is used up.
     */
    public static final GameRules.Key<GameRules.BooleanValue> PLAYER_GENE_INJECTION = MixinGameRulesAccessor
        .blib$register(
            "humanPlayerGeneInjection",
            GameRules.Category.PLAYER,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * {@code false}: carried items (MixinItem_GiveRads) and player-placed radioactive blocks (RadiatedBlock.isSilenced)
     * give no radiation. Natural ore, nuke trinitite and fallout, irradiated resin and radiation attacks are untouched.
     * Read every tick. Named without the "human" prefix on purpose.
     */
    public static final GameRules.Key<GameRules.BooleanValue> RADIOACTIVE_ITEMS = MixinGameRulesAccessor
        .blib$register(
            "radioactiveItems",
            GameRules.Category.PLAYER,
            MixinGameRulesBooleanValueAccessor.blib$create(true)
        );

    /**
     * {@code true}: enchantments in {@code #avp_human:gun_blocked} (Infinity and Mending by default) are refused by
     * guns and stripped from any that have them. {@code false}: guns take Infinity or Mending, never both, as with
     * bows. Infinity on a gun reloads without using ammo while at least one is carried. See GunEnchantmentControl.
     */
    public static final GameRules.Key<GameRules.BooleanValue> GUN_ENCHANTMENT_CONTROL = MixinGameRulesAccessor
        .blib$register(
            "gunEnchantmentControl",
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
