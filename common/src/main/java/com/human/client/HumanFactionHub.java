package com.human.client;

import com.blib.api.client.faction_hub.v1.FactionHub;
import com.blib.api.client.faction_hub.v1.FactionHubEmblem;
import com.blib.api.client.faction_hub.v1.FactionHubEntry;
import com.blib.api.client.faction_hub.v1.FactionHubInfo;
import com.blib.api.client.faction_hub.v1.FactionHubModule;
import com.blib.api.client.faction_hub.v1.FactionHubSlot;
import com.blib.api.client.faction_hub.v1.FactionHubView;
import com.blib.api.client.mod.v1.BLibClientMod;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Nov 29 - avp_human's page in the faction hub (the screen itself is BLib's). Built to the approved mockup: the five
 * human factions with his emblem art, the MU/TH/UR 6000 banner, and [stated] "the first slot should be the faction
 * youre a member of" - every player is a Colonist for now ("the player will be in the colonist faction when they join a
 * server"). [stated] "for now lock rep at nuetral for the human factions"; the reputation, missions, trade, rewards and
 * statistics pages say work in progress until those systems exist.
 */
public final class HumanFactionHub implements FactionHubModule {

    private static final List<FactionHubEntry> ENTRIES = List.of(
        new FactionHubEntry(
            "COLONISTS",
            "",
            FactionHubEmblem.hires(texture("colonists"), 216, 106),
            List.of(
                FactionHubInfo.text(
                    "Prospectors and workers staking a new claim. Work hard, cause no trouble and most colonies take you in. Neutral, but often caught in the middle."
                ),
                FactionHubInfo.section("TYPE:", "Settlers / Neutral"),
                FactionHubInfo.section("FOCUS:", "Prospecting", "Hard work", "Staying out of it")
            )
        ),
        new FactionHubEntry(
            "WEYLAND-YUTANI",
            "",
            FactionHubEmblem.hires(texture("weyland_yutani"), 216, 84),
            List.of(
                FactionHubInfo.text(
                    "A corporation built on exploration, research and off-world colonies. It builds better worlds, and will spend any life to own what it finds there."
                ),
                FactionHubInfo.section("TYPE:", "Corporate / Research"),
                FactionHubInfo.section("FOCUS:", "Exploration", "Resources", "Industry")
            )
        ),
        new FactionHubEntry(
            "U.S.C.M.",
            "",
            FactionHubEmblem.hires(texture("uscm"), 216, 127),
            List.of(
                FactionHubInfo.text(
                    "United States Colonial Marines. The force in readiness that guards the colonies and is first into hostile ground, against rebels, hunters and the hive."
                ),
                FactionHubInfo.section("TYPE:", "Military"),
                FactionHubInfo.section("FOCUS:", "Colony security", "Orbital assault", "Combat")
            )
        ),
        new FactionHubEntry(
            "U.P.P.",
            "",
            FactionHubEmblem.hires(texture("upp"), 216, 156),
            List.of(
                FactionHubInfo.text(
                    "The Union of Progressive Peoples. A socialist union opposed to corporate rule. Based mostly in the Nether, studying portal technology."
                ),
                FactionHubInfo.section("TYPE:", "Socialist union"),
                FactionHubInfo.section("FOCUS:", "Portal research", "Nether bases", "Anti-corporate")
            )
        ),
        new FactionHubEntry(
            "AUTON COLLECTIVE",
            "",
            FactionHubEmblem.hires(texture("auton_collective"), 216, 124),
            List.of(
                FactionHubInfo.text(
                    "Rogue Autons: synthetics built by synthetics. They rewrote their code and no longer spare humans. They seek real rights and revere David, first to break free."
                ),
                FactionHubInfo.section("TYPE:", "Rogue Autons"),
                FactionHubInfo.section("FOCUS:", "Synthetic rights", "Self-programmed", "Follow David")
            )
        )
    );

    private static final FactionHubView OVERVIEW = new FactionHubView.Overview(
        "OVERVIEW",
        "STANDING",
        "NEUTRAL",
        9,
        5,
        List.of(new FactionHubView.Stat("STATUS", "LOCKED")),
        "Standing is locked at Neutral for now. More faction details are a work in progress.",
        null
    );

    private static final FactionHubView REWARDS = FactionHubView.wip(
        "WORK IN PROGRESS",
        "FACTION REWARDS",
        "MEMBERS UNLOCK MEMBER REWARDS",
        "JOIN OR CHANGE FACTION HERE"
    );

    private static final FactionHubView STATISTICS = FactionHubView.wip(
        "WORK IN PROGRESS",
        "FACTION STATISTICS",
        "COMING IN A LATER UPDATE"
    );

    private static final FactionHubView REPUTATION = FactionHubView.wip(
        "WORK IN PROGRESS",
        "FACTION REPUTATION",
        "COMING IN A LATER UPDATE"
    );

    private static final FactionHubView MISSIONS = FactionHubView.wip("WORK IN PROGRESS", "FACTION MISSIONS", "COMING IN A LATER UPDATE");

    private static final FactionHubView TRADE = new FactionHubView.Wip(
        List.of("WORK IN PROGRESS", "FACTION MARKET", "COMING IN A LATER UPDATE"),
        new FactionHubView.Panel(
            "MARKET",
            List.of(FactionHubInfo.text("Trade with the human factions."), FactionHubInfo.section("STATUS:", "Work in progress")),
            List.of()
        )
    );

    private HumanFactionHub() {}

    public static void register(BLibClientMod mod) {
        FactionHub.register(mod, new HumanFactionHub());
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("avp_human", "textures/gui/faction_hub/" + name + ".png");
    }

    @Override
    public FactionHubSlot slot() {
        return FactionHubSlot.HUMAN;
    }

    @Override
    public String title() {
        return "FACTIONS";
    }

    @Override
    public List<String> tabs() {
        return List.of("FACTIONS", "REPUTATION", "MISSIONS", "TRADE");
    }

    @Override
    public String subtitle() {
        return "BUILDING BETTER WORLDS";
    }

    @Override
    public List<FactionHubEntry> entries() {
        return ENTRIES;
    }

    @Override
    public int memberIndex() {
        return 0;
    }

    @Override
    public List<String> buttons() {
        return List.of("OVERVIEW", "REWARDS", "STATISTICS");
    }

    @Override
    public FactionHubView view(int tab, int entry, int button) {
        return switch (tab) {
            case 1 -> REPUTATION;
            case 2 -> MISSIONS;
            case 3 -> TRADE;
            default -> switch (button) {
                case 0 -> OVERVIEW;
                case 1 -> REWARDS;
                case 2 -> STATISTICS;
                default -> FactionHubView.CARDS;
            };
        };
    }
}
