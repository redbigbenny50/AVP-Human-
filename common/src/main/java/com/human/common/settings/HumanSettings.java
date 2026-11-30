package com.human.common.settings;

import com.blib.api.common.settings.v1.BLibSettings;
import com.blib.api.common.settings.v1.GameRuleSettings;
import com.blib.api.common.settings.v1.MobStats;
import com.blib.api.common.settings.v1.SettingsModule;
import com.blib.api.common.settings.v1.SettingsSection;
import com.human.Human;
import com.human.common.registry.init.HumanGameRules;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;

import java.util.ArrayList;
import java.util.List;

/**
 * Nov 30 - avp_human's pages on the shared settings screen ({@code /avp human settings}): its game rules and its mobs'
 * stats. The player's own HUD options (MY SETTINGS) are added from client start-up, see HumanClientSettings.
 */
public final class HumanSettings {

    private HumanSettings() {}

    public static void register() {
        BLibSettings.register(new SettingsModule("human", "HUMAN", 20, HumanSettings::server, List::of));
        MobStats.register("human", "avp_human-mobstats.json", HumanSettings::mobGroups);
    }

    private static List<SettingsSection> server() {
        return List.of(
            new SettingsSection(
                "GAME RULES",
                List.of(
                    GameRuleSettings.bool(
                        HumanGameRules.RADIOACTIVE_ITEMS,
                        "Radioactive Items",
                        "Radioactive items, and radioactive blocks a player placed, give off radiation. Natural ore, nuke ground and attacks are radioactive whatever this says. Off: items and placed blocks are safe."
                    ),
                    GameRuleSettings.bool(
                        HumanGameRules.GUN_ENCHANTMENT_CONTROL,
                        "Gun Enchant Control",
                        "Keeps the enchantments on the gun enchantment list off guns. Off: any enchantment can go on a gun, but Infinity and Mending still can't share one, like on a bow."
                    ),
                    GameRuleSettings.bool(
                        HumanGameRules.PLAYER_GENE_INJECTION,
                        "Self Injection",
                        "Players can inject genes into themselves for a 3 day infusion. Off: a self injection is refused with a message and nothing is used up."
                    ),
                    GameRuleSettings.bool(
                        HumanGameRules.BONUS_EMBRYO_CROWD_CAP,
                        "Embryo Crowd Cap",
                        "Extra babies from the bonus embryo gene are not born while 60 or more of the same animal live within 32 blocks. Off: no limit."
                    ),
                    GameRuleSettings.bool(
                        HumanGameRules.MARINE_TARGET_SCAN_CAP,
                        "Marine Scan Cap",
                        "Marines look for targets nearest first and stop after a few, instead of checking every mob around them. Saves server time when there are many marines."
                    ),
                    GameRuleSettings.bool(
                        HumanGameRules.MARINE_AI_LOD,
                        "Marine AI Distance",
                        "Marines far from every player think less often. Off: every marine thinks every tick."
                    )
                )
            ),
            MobStats.section("human", "Marines and others already in the world change at once.")
        );
    }

    /** Every avp_human mob with stats, one group each. */
    private static List<MobStats.Group> mobGroups() {
        var groups = new ArrayList<MobStats.Group>();

        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);

            if (!Human.MOD_ID.equals(id.getNamespace()) || !hasAttributes(type)) {
                continue;
            }

            var only = List.<EntityType<?>>of(type);
            groups.add(new MobStats.Group(id.getPath(), title(id.getPath()), () -> only));
        }

        return groups;
    }

    @SuppressWarnings("unchecked")
    private static boolean hasAttributes(EntityType<?> type) {
        try {
            return DefaultAttributes.hasSupplier(type) && DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type) != null;
        } catch (RuntimeException exception) {
            return false;
        }
    }

    /** "wy_spec_ops_elite" reads "W-Y Spec Ops Elite"; "wy_ape_trooper" reads "W-Y APE Trooper". */
    private static String title(String path) {
        var out = new StringBuilder();

        for (var word : path.split("_")) {
            if (word.isEmpty()) {
                continue;
            }

            var shown = switch (word) {
                case "wy" -> "W-Y";
                case "ape" -> "APE";
                default -> Character.toUpperCase(word.charAt(0)) + word.substring(1);
            };
            out.append(out.isEmpty() ? "" : " ").append(shown);
        }

        return out.toString();
    }
}
