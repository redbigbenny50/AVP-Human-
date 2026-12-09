package com.human.common.registry.tag;

import com.human.HumanResources;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public class HumanItemTags {

    public static final TagKey<Item> AMMO_ITEMS = create("ammo_items");

    /**
     * Potency tiers for carried radiation sources. Everything hot is in {@code radioactive_items} (what the lead chest
     * intercepts); these sub-tags mark things worse to carry. A member of neither is baseline strength.
     */
    public static final TagKey<Item> HIGHLY_RADIOACTIVE_ITEMS = create("highly_radioactive_items");

    public static final TagKey<Item> EXTREMELY_RADIOACTIVE_ITEMS = create("extremely_radioactive_items");

    public static final TagKey<Item> DAGGERS = create("daggers");

    /** Sidearms fit only the wall weapon rack (refused on the tall floor racks). */
    public static final TagKey<Item> SIDEARMS = create("sidearms");

    /** What dresses an aquarium floor: coral, coral fans, kelp, seagrass and the like. */
    public static final TagKey<Item> AQUARIUM_DECORATIONS = create("aquarium_decorations");

    /**
     * Helmets a Gigeresque facehugger won't go for: a sealed face mask leaves nothing to grip. See
     * {@code MixinGigEntityUtils_FacehuggerProofMask}. Holds the APE helmet; packs can add more.
     */
    public static final TagKey<Item> FACEHUGGER_PROOF_HELMETS = create("facehugger_proof_helmets");

    /**
     * Armour that keeps cryofluid out, worn as a full set: the MK50, and through Ad Astra's
     * {@code freeze_resistant_armor} tag any other mod's cold suit.
     */
    public static final TagKey<Item> CRYO_PROTECTIVE_ARMOR = create("cryo_protective_armor");

    /**
     * What the electronics workstation makes: components, the terminal, the machine block. It only crafts members of
     * this tag (see ElectronicsCrafting), so packs teach it more by adding here.
     */
    public static final TagKey<Item> ELECTRONICS = create("electronics");

    /**
     * The workstation's GENERATORS tab: generators, their parts, batteries, charging hubs and fuse panels. Members must
     * also be in {@link #ELECTRONICS}; this tag only picks the tab.
     */
    public static final TagKey<Item> WORKSTATION_GENERATORS = create("workstation_generators");

    /**
     * What the Machinist's Workbench makes: the base edition of each machine (faction editions come from the
     * fabricator) and the upgrade cards. Complex parts are never made here; they must be in its storage.
     */
    public static final TagKey<Item> MACHINIST = create("machinist");

    /** Which of the workbench's items show on its UPGRADES tab. Everything else is on MACHINES. */
    public static final TagKey<Item> MACHINIST_UPGRADES = create("machinist_upgrades");

    /**
     * Basic parts the workbench crafts on the way when storage lacks them (vanilla furnaces, pistons, buckets, nuggets
     * and storage blocks from ingots). Never listed on its screen.
     */
    public static final TagKey<Item> MACHINIST_PARTS = create("machinist_parts");

    /** Items the grinder will not decraft; empty by default, for pack makers to fill. */
    public static final TagKey<Item> NO_DECRAFT = create("no_decraft");

    public static final TagKey<Item> GUNS = create("guns");

    public static final TagKey<Item> INDUSTRIAL_GLASS = create("industrial_glass");

    public static final TagKey<Item> INDUSTRIAL_GLASS_BLOCK = create("industrial_glass_block");

    public static final TagKey<Item> INDUSTRIAL_GLASS_PANE = create("industrial_glass_pane");

    public static final TagKey<Item> LITHIUM = create("lithium");

    public static final TagKey<Item> MK50_ARMOR = create("mk50_armor");

    public static final TagKey<Item> MK50_ARMOR_REPAIR_INGREDIENTS = create("mk50_armor_repair_ingredients");

    public static final TagKey<Item> PADDING_BLOCKS = create("padding_blocks");

    public static final TagKey<Item> PLASTIC = create("plastic");

    public static final TagKey<Item> PLASTIC_BLOCKS = create("plastic_blocks");

    public static final TagKey<Item> PRESSURE_ARMOR = create("pressure_armor");

    public static final TagKey<Item> PRESSURE_ARMOR_REPAIR_INGREDIENTS = create("pressure_armor_repair_ingredients");

    public static final TagKey<Item> RADIATION_CURE_ITEMS = create("radiation_cure_items");

    public static final TagKey<Item> RADIATION_RESISTANT_ARMORS = create("radiation_resistant_armors");

    public static final TagKey<Item> RADIOACTIVE_ITEMS = create("radioactive_items");

    /**
     * The sibling mods' music disc fragments, one tag each. A loot table naming an unregistered item fails to load
     * whole, and avp_alien and avp_predator are optional; tag entries can be {@code required: false}. One tag per mod
     * so each fragment keeps its own loot weight.
     */
    public static final TagKey<Item> ALIEN_MUSIC_DISC_FRAGMENTS = create("loot/alien_music_disc_fragments");

    public static final TagKey<Item> PREDATOR_MUSIC_DISC_FRAGMENTS = create("loot/predator_music_disc_fragments");

    /** Base resin blocks from every alien strain, the industrial furnace's shortcut into plastic. */
    public static final TagKey<Item> RESIN_BLOCKS = create("resin_blocks");

    public static final TagKey<Item> STEEL_ARMOR_REPAIR_INGREDIENTS = create("steel_armor_repair_ingredients");

    public static final TagKey<Item> TACTICAL_ARMOR_REPAIR_INGREDIENTS = create("tactical_armor_repair_ingredients");

    public static final TagKey<Item> TITANIUM_ARMOR_REPAIR_INGREDIENTS = create("titanium_armor_repair_ingredients");

    public static final TagKey<Item> URANIUM_NUGGET_LIKE = create("uranium_nugget_like");

    public static final TagKey<Item> WY_APE_ARMOR = create("wy_ape_armor");

    public static final TagKey<Item> WY_APE_ARMOR_REPAIR_INGREDIENTS = create("wy_ape_armor_repair_ingredients");

    public static final TagKey<Item> WY_COMMANDO_ARMOR = create("wy_commando_armor");

    public static final TagKey<Item> WY_COMMANDO_ARMOR_REPAIR_INGREDIENTS = create("wy_commando_armor_repair_ingredients");

    public static final TagKey<Item> WY_ELITE_ARMOR = create("wy_elite_armor");

    public static final TagKey<Item> WY_ELITE_ARMOR_REPAIR_INGREDIENTS = create("wy_elite_armor_repair_ingredients");

    /**
     * Weapons the Cryo Station may Frost Coat that FrostCoating.canCoat's rules miss (swords, axes, tridents, maces and
     * anything adding main hand attack damage are in already). Datapackable.
     */
    public static final TagKey<Item> FROST_COATABLE = create("frost_coatable");

    private static TagKey<Item> create(String name) {
        return TagKey.create(Registries.ITEM, HumanResources.location(name));
    }
}
