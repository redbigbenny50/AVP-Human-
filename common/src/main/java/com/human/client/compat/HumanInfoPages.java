package com.human.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerInfo;
import com.human.Human;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * The avp_human information pages, shown in JEI, REI and EMI through BLib's shared viewer pages.
 * <p>
 * Each page names its items by selector, resolved when the viewer asks: an exact id, {@code prefix*} / {@code *suffix},
 * {@code @id} for an item and its W-Y / USCM editions, {@code !id} to leave one out. Missing items are skipped, and a
 * page that finds none shows nothing.
 */
public final class HumanInfoPages {

    private static final String NS = Human.MOD_ID;

    private HumanInfoPages() {}

    public static void register() {
        page(
            "bauxite_ore_0",
            new String[] { "bauxite_ore" },
            "Bauxite Ore",
            "Found in the Overworld between Y 9 and 79, and also high up in mountains (up to the build limit)."
        );
        page(
            "galena_ore_1",
            new String[] { "galena_ore" },
            "Galena Ore",
            "Found in the Overworld between Y 9 and 96. Lead also generates thickly in Swamps and Mangrove Swamps (Y -64 to 64)."
        );
        page(
            "lithium_ore_2",
            new String[] { "lithium_ore" },
            "Lithium Ore",
            "Found in the Overworld between Y 9 and 40, and more often in Deserts and Badlands (Y 9 to 64)."
        );
        page(
            "monazite_ore_3",
            new String[] { "monazite_ore" },
            "Monazite Ore",
            "Rare in the Overworld between Y 0 and 16. Much more common in Jungles (Y -48 to 48)."
        );
        page(
            "zinc_ore_4",
            new String[] { "zinc_ore", "deepslate_zinc_ore" },
            "Zinc Ore",
            "Found in the Overworld between Y -16 and 112, and in Dripstone Caves."
        );
        page(
            "titanium_ore_5",
            new String[] { "deepslate_titanium_ore" },
            "Titanium Ore",
            "Found deep in the Overworld, between Y -128 and 0."
        );
        page(
            "autunite_ore_6",
            new String[] { "autunite_ore" },
            "Autunite Ore",
            "Found inside autunite geodes underground in the Overworld. Also turns up in some chest loot."
        );
        page(
            "silica_gravel_7",
            new String[] { "silica_gravel" },
            "Silica Gravel",
            "Generates in patches in the Overworld between Y 0 and 80. River beds and ocean floors are the easiest places to find it."
        );
        page(
            "weapon_blueprints_8",
            new String[] { "blueprint_*", "!blueprint_chip", "!blueprint_block" },
            "Weapon Blueprints",
            "Found in chest loot. Where each one turns up:",
            "- M88MOD4 Combat Pistol: village houses and shops.",
            "- M88MOD4, M37-12 Shotgun, ZX-76 Shotgun: desert pyramids, jungle temples, pillager outposts, dungeons.",
            "- Those three plus F903WE Rifle and M4RA Battle Rifle: ancient cities, mineshafts, strongholds, woodland mansions.",
            "- M41A Pulse Rifle, M42A3 Sniper Rifle, M6B Rocket Launcher, M56 Smartgun, Old Painless: End city treasure.",
            "- Sevastopol Flamethrower: bastion treasure (always) and nether fortresses (1 in 3).",
            "- F903WE Rifle: also ocean ruin chests (1 in 10 big, 1 in 20 small) and trail ruins digs.",
            "- M42A3 Sniper Rifle: also pillager outpost tower chests (1 in 10).",
            "- Also in marine, commander and mining camp chests (chem thrower, F903WE, M37-12, M42A3, M4RA, M6B, M88MOD4, ZX-76, Sevastopol).",
            "Put a blueprint in the Fabricator's drive to let it print that weapon."
        );
        page(
            "blueprint_chip_9",
            new String[] { "blueprint_chip" },
            "Blueprint Chip",
            "Made by the Blueprint Table: scan an item into it to record it on a chip. The scanned item is destroyed (\"dissolved for 100% accuracy\"). The chip lets a Fabricator make that item."
        );
        page(
            "latex_10",
            // "latex" is the liquid block, which has no item, so the bucket and canister carry this page.
            new String[] { "latex_bucket", "latex_canister" },
            "Latex",
            "Made by the Electric Press from Jungle Logs (the log is used up), or tapped from a living jungle tree with a Latex Tap - a placed log doesn't count; one tap per tree, up to 4 on a large jungle tree. The tap drips into a cauldron up to 8 blocks below it. Use an empty bucket on the full cauldron before it dries to get a Latex Bucket; left alone it dries into a Latex Block. An item pipe or hopper under the cauldron takes the hardened block out on its own."
        );
        page(
            "honey_11",
            new String[] { "honey_bucket" },
            "Honey",
            "Made by the Electric Press from bee nests, beehives, honey blocks or honeycomb blocks, or harvested with an empty bucket from a mob carrying the Honey harvest gene. The Electric Freezer turns it back into honey blocks. Like latex, it dries when left out."
        );
        page(
            "cryofluid_12",
            new String[] { "cryofluid_bucket" },
            "Cryofluid",
            "Made by pressing Cryogel in the Electric Press (250 mB per Cryogel). Cryogel is crafted from Slimeball + Blue Ice. Cryofluid is the fuel for the Cryotube Controller and freezes anything standing in it unless they wear a full environmental suit."
        );
        page(
            "xeno_acid_13",
            new String[] { "xeno_acid_bucket", "nether_xeno_acid_bucket", "irradiated_xeno_acid_bucket" },
            "Xeno Acid",
            "Made by pressing xenomorph chitin in the Electric Press (100 mB per chitin): normal chitin makes Xeno Acid, nether chitin Nether Xeno Acid, irradiated chitin Irradiated Xeno Acid. Fill a bucket from a source block of it. Needs AVP: Alien installed."
        );
        page(
            "gas_tanks_14",
            new String[] { "acidium_tank", "nether_acidium_tank", "irradium_tank", "cryo_tank" },
            "Gas Tanks",
            "Made by the Vaporizer, which turns a liquid into gas inside an aluminum tank. These feed the chem thrower and gas distributors."
        );
        // Harvest genes: brushing, shearing, milking and bowl-feeding, and what they give.
        page(
            "harvest_genes_51",
            new String[] { "syringe", "gene_reader" },
            "Harvest Genes",
            "Brushable, Shearable, Milkable and Bowl-feeding let a mob be harvested with a brush, shears, bucket or bowl. Drawing from a donor also takes what it gives - an armadillo's scutes, a sheep's wool, a rabbit's hide - so whatever you inject it into gives the same. Harvest genes work on the injected mob straight away, and when both parents carry one, the baby gets both doses. Shears give wool from fluffy mobs and leather from the rest; a bowl gives mushroom stew from passive animals and a suspicious stew from anything else. Data packs can set what any mob gives in harvest_products files. Undead, constructs, spirits and bosses carry no harvest genes."
        );

        // The Uranium Processor.
        page(
            "uranium_processor_50",
            new String[] { "uranium_processor", "wy_uranium_processor", "uscm_uranium_processor" },
            "Uranium Processor",
            "Spins four lead chambers, heating and pressurising one dust in each into uranium. Four autunite dust (one per chamber) make one uranium ingot. Any other mod's uranium dust follows that mod's own smelting: one dust per chamber, so four chambers of a 1:1 dust make four ingots. One kind of dust at a time: every chamber must hold the same dust. Hoppers and pipes fill the chambers evenly. Runs on 60 FE/t from the back. The chambers are lead-lined: nothing inside it is radioactive until you take it out."
        );
        page(
            "filled_canisters_15",
            new String[] { "latex_canister", "lava_canister", "milk_canister", "powder_snow_canister", "water_canister" },
            "Filled Canisters",
            "Fill an empty canister by using it on a source (a fluid source block, powder snow, a cow for milk) or from a pipe or tank. Canisters hold any fluid; their colour comes from what's inside. Shift + left-click places a canister down as a block."
        );
        page(
            "substance_bucket_16",
            new String[] { "substance_bucket" },
            "Substance Bucket",
            "Harvested from a mob carrying a harvest gene whose substance has no fluid or block (like ink). Craft it back into 9 of that item."
        );
        page(
            "gene_tube_filled_17",
            new String[] { "gene_tube" },
            "Gene Tube (filled)",
            "Made by the Gene Separator: it splits a syringe into one tube per gene, holding all of that gene's doses. Identical tubes (same gene, value and donor) stack to 16."
        );
        page(
            "genetic_research_18",
            new String[] { "genetic_research" },
            "Genetic Research",
            "Printed from the Gene Analyzer's PRINT tab. Using it teaches the reader every gene and species printed on it - this is how players share what they've learned."
        );
        page(
            "tactical_camo_armour_19",
            new String[] { "tactical_camo_helmet", "tactical_camo_chestplate", "tactical_camo_leggings", "tactical_camo_boots" },
            "Tactical Camo Armour",
            "Worn by tactical marines. Each piece has an 8.5% chance to drop when one is killed."
        );
        page(
            "w_y_commando_armour_20",
            new String[] { "wy_commando_helmet", "wy_commando_chestplate", "wy_commando_leggings" },
            "W-Y Commando Armour",
            "Worn by Weyland-Yutani commandos. Each piece has an 8.5% chance to drop when one is killed."
        );
        page(
            "w_y_elite_armour_21",
            new String[] { "wy_elite_helmet", "wy_elite_chestplate", "wy_elite_leggings", "wy_elite_boots" },
            "W-Y Elite Armour",
            "Worn by Weyland-Yutani elites. Each piece has an 8.5% chance to drop when one is killed."
        );
        page(
            "w_y_faction_license_22",
            new String[] { "wy_faction_license" },
            "W-Y Faction License",
            "Sold by the Electrician colonist. Lets the Fabricator make the Weyland-Yutani edition of a machine."
        );
        page(
            "uscm_faction_license_23",
            new String[] { "uscm_faction_license" },
            "USCM Faction License",
            "Sold by the Commissary villager. Lets the Fabricator make the USCM edition of a machine."
        );
        page(
            "sentry_turret_24",
            new String[] { "sentry_turret" },
            "Sentry Turret",
            "Not crafted - sold by the Commissary villager. Needs power (50 FE per shot) from a battery slot or a fuse panel."
        );
        page(
            "skin_kit_25",
            new String[] { "skin_kit" },
            "Skin Kit",
            "Changes a sentry turret's skin. The W-Y kit is sold by the Electrician colonist; the USCM kit by the Commissary villager (it also turns a reskinned turret back to USCM)."
        );
        page(
            "trinitite_26",
            new String[] { "trinitite_block" },
            "Trinitite",
            "Created where a nuclear blast scorches sand and similar blocks at the edge of the crater."
        );
        page(
            "ash_ball_27",
            new String[] { "ash_ball" },
            "Ash Ball",
            "Dropped by Ash, which a nuclear explosion lays over the land around the blast."
        );
        page(
            "w_y_music_disc_fragment_28",
            new String[] { "wy_music_disc_1_fragment" },
            "W-Y Music Disc Fragment",
            "Found in mining camp chests (the foreman's and personal chests). Collect 9 to craft the music disc."
        );
        page(
            "creative_blocks_29",
            new String[] { "creative_battery", "creative_fluid_tank", "infinite_power_generator" },
            "Creative Blocks",
            "Creative-mode testing blocks. Not obtainable in survival."
        );
        page(
            "electrician_uniform_30",
            new String[] { "electrician_hard_hat", "electrician_jacket" },
            "Electrician Uniform",
            "Worn by the Electrician colonist. Not obtainable by players."
        );
        page(
            "gene_reader_31",
            new String[] { "gene_reader" },
            "Gene Reader",
            "- Right-click a creature to read its genes; shift + right-click to read yourself. Reading a living creature PROFILES its species.",
            "- Put a filled syringe in its slot to see everything in it, fully named. Unnamed syringes are named SAMPLE-<SPECIES>-<number>.",
            "- The SYRINGE tab keeps its last reading. The HISTORY tab keeps your last 20 samples - OPEN REPORT shows any of them again.",
            "- The reader only shows; it never teaches genes. That's the Gene Analyzer's job.",
            "- Runs on charge: each reading costs 500 FE, 200 readings from full (100,000 FE). Recharge it on a charging hub's plate or any charger. It never breaks. Free in creative."
        );
        // The wiring tool: what it does, and its charge.
        page(
            "wiring_tool_52",
            new String[] { "wiring_tool" },
            "Wiring Tool",
            "- Right-click any machine, cable, generator or store for its power and its grid's generation, demand and storage. Right-click a pipe for its network readout.",
            "- Shift + right-click a machine to switch it off or on; shift + right-click a face of a battery, charging hub or generator to open or close its breaker.",
            "- Right-click a fuse panel then a device (or the device first) to wire it; again to disconnect. Machines need a hub upgrade. Shift + right-click the air clears the selection.",
            "- Shift + right-click a resonator to see its field through walls.",
            "- While it is in your hand, every cable within 24 blocks shows through walls and facades, one colour per grid. A run that changes colour is cut there; a cable end boxed in red leads nowhere.",
            "- Runs on charge: each readout, switch or finished connection costs 500 FE, 200 uses from full (100,000 FE). Selecting is free. Recharge it on a charging hub's plate or any charger. Free in creative. Made at the Electronics Workstation or a crafting table."
        );
        page(
            "syringe_32",
            new String[] { "syringe" },
            "Syringe",
            "- Empty: right-click a creature to draw a sample of all its genes (one dose each). The creature then can't be drawn from for a while.",
            "- Full: right-click a creature (or yourself) to inject it. Each injection costs genetic integrity; each extra gene in the syringe costs more.",
            "- Shift + right-click switches between draw, inject and empty.",
            "- A syringe's genes show as ??? in its tooltip until a Gene Analyzer has taught them to you."
        );
        page(
            "gene_analyzer_33",
            new String[] { "@gene_analyzer" },
            "Gene Analyzer",
            "- Scans a syringe (needs power; slower on a weak grid, pauses without power).",
            "- Every scan stamps the syringe ANALYZED.",
            "- If you have PROFILED the donor species with a Gene Reader, the scan teaches you its genes - their names then show everywhere (tooltips, tubes, machine lists). If not, profile it, then scan again.",
            "- The PRINT tab prints Genetic Research to share what you know.",
            "- Too complex for a crafting table: print it in a fabricator from its blueprint chip. The Geneticist sells the chip for 5 diamonds."
        );
        page(
            "gene_separator_34",
            new String[] { "@gene_separator" },
            "Gene Separator",
            "- Splits a syringe into one gene tube per gene (each tube holds all of that gene's doses). Needs empty gene tubes loaded and power.",
            "- Short of tubes or output space, it splits the genes it has room for and leaves the rest in the syringe for the next run.",
            "- Its item port takes empty tubes and filled syringes, and gives back each syringe once it is empty, so it can be automated.",
            "- Takes any syringe, analyzed or not. Costs no integrity and returns the syringe empty.",
            "- Can send finished tubes straight into Gene Storage on the same power grid.",
            "- Too complex for a crafting table: print it in a fabricator from its blueprint chip. The Geneticist sells the chip for 5 diamonds."
        );
        page(
            "gene_storage_35",
            new String[] { "@gene_storage" },
            "Gene Storage",
            "- Holds up to 90 filled gene tubes and shows them on its carousel.",
            "- Machines on the same power grid can see it. Several storages fill nearest first; set one ISOLATED to keep it separate.",
            "- Too complex for a crafting table: print it in a fabricator from its blueprint chip. The Geneticist sells the chip for 5 diamonds."
        );
        page(
            "gene_recombinator_36",
            new String[] { "@gene_recombinator" },
            "Gene Recombinator",
            "- Raises a sample tube by one dose: load the sample plus two tubes of the same gene in the arms. The two tubes come back empty.",
            "- Never goes past the gene's cap. Only base and loot/harvest genes recombine - not mutations or defects.",
            "- Can pull tubes from networked Gene Storage (PULL FROM NETWORK).",
            "- Too complex for a crafting table: print it in a fabricator from its blueprint chip. The Geneticist sells the chip for 5 diamonds."
        );
        page(
            "gene_splicer_37",
            new String[] { "@gene_splicer" },
            "Gene Splicer",
            "- Combines up to 5 gene tubes into one injectable syringe (labelled SPLICED). Needs an empty syringe.",
            "- No duplicate genes in one syringe. At most one mutation per category; defects are allowed but warned about.",
            "- The used tubes come back empty.",
            "- Too complex for a crafting table: print it in a fabricator from its blueprint chip. The Geneticist sells the chip for 5 diamonds."
        );
        page(
            "geneticist_station_38",
            new String[] { "geneticist_station" },
            "Geneticist Station",
            "- Cleanses a syringe: put in a syringe (an empty one makes a pure cleansing shot) and a Cleanser. The result restores genetic integrity when injected.",
            "- One cleanse per syringe. Needs no power. The Cleanser is crafted from an empty gene tube and a diamond.",
            "- The Geneticist colonist's job site. He sells syringes, gene tubes, the gene reader, the Cleanser, Building Better Life and the gene machine blueprint chips."
        );
        page(
            "electric_machines_39",
            new String[] {
                "electric_furnace",
                "electric_smoker",
                "electric_blast_furnace",
                "electric_industrial_furnace",
                "electric_grinder",
                "electric_press",
                "electric_hydrator",
                "electric_freezer" },
            "Electric Machines",
            "- Need power; they draw only while working.",
            "- Each face can be set to take items IN, send them OUT, BOTH or OFF (port buttons on the screen). By default items go in at the top and left and come out at the bottom and right.",
            "- The FILTER panel limits what the machine accepts. Upgrade cards: Speed (1.5x each, stack up to 4), Efficiency, Hub Chip (bind to a fuse panel with no wire), Redstone control."
        );
        page(
            "pipes_40",
            new String[] { "fluid_pipe", "item_pipe" },
            "Pipes",
            "- Connect machines, tanks and storage - ours and other mods'. Pipes hold nothing themselves; items and fluids move straight between the ends.",
            "- Right-click a pipe's END (where it meets a block) with a bare hand to set its direction, priority and filter."
        );
        page(
            "cable_41",
            new String[] { "cable" },
            "Cable",
            "- Carries power between generators, batteries and machines. Cables hold no power and have no transfer limit.",
            "- Works with other mods' power (FE): the flange colour shows direction - red into the other block, green out of it, yellow both."
        );
        page(
            "cryotubes_42",
            new String[] { "@cryotube_controller", "cryoconduit", "cryotank" },
            "Cryotubes",
            "- Build a cryotank from cryotank blocks in a square-based shape (1x1 up to 15x15, any height), connect it to a Cryotube Controller with Cryoconduit, and give the controller power plus Cryofluid through its top port.",
            "- Put a creature in by right-clicking the tank while leading it (lead, capture chain or Titanium Capture Cord). It must fit; one creature per tank.",
            "- A tank uses fuel and power only while it holds a creature. If power is truly lost, the creature thaws and breaks out after a countdown - bigger tanks thaw slower.",
            "- Release a creature from the controller's screen.",
            "- Right-click a tank with an empty hand to read it out. Sneak and right-click with both hands empty to turn the creature inside, 45 degrees a click."
        );
        page(
            "fabricator_43",
            new String[] { "@fabricator" },
            "Fabricator",
            "- Makes items from raw materials, like a 3D printer. It works out the raw materials a recipe needs and uses finished parts you already have as shortcuts.",
            "- It can only make items it has a Blueprint Chip for. A W-Y or USCM Faction License lets it make those editions.",
            "- Pipes put materials in and take finished prints out."
        );
        page(
            "canister_44",
            new String[] { "canister" },
            "Canister",
            "- Holds any fluid. Fill it from a source or a pipe; empty it with a bucket or a pipe.",
            "- Shift + left-click places it as a block. Placed: pipes fill it from the top and drain it from the bottom."
        );
        page(
            "aquarium_tank_45",
            new String[] { "aquarium_tank" },
            "Aquarium Tank",
            "Place tanks side by side and on top of each other and they join into one tank - up to 20 long, 20 wide and 18 tall. In bigger tanks kelp, rocks and driftwood grow larger, and coral grows into reef structures up to 3 blocks high and wide.",
            "Right-click with a fish bucket, a sea creature's spawn egg or a full Specimen Net to add a creature. An empty bucket takes the last one back out.",
            "Coral, coral fans, kelp, seagrass, sea pickles, logs and stone decorate the sand floor (logs become driftwood, stone a pile of rocks).",
            "Sneak and right-click with an empty hand to open the tank's screen.",
            "Bigger creatures need a longer tank - a dolphin needs 3 blocks, a turtle 2. The top row glows as a lamp."
        );
        page(
            "aquarium_46",
            new String[] { "@aquatic_terrarium" },
            "Aquarium",
            "Holds up to 2 small creatures: right-click with a fish bucket, a sea creature's spawn egg or a full Specimen Net. An empty bucket takes one back out. Breaking it drops them."
        );
        page(
            "specimen_net_47",
            new String[] { "specimen_net" },
            "Specimen Net",
            "Use it on a sea creature to catch it: fish, squid, dolphins, turtles, guardians, and the sea creatures of other mods such as Hybrid Aquatic, Abyssia and Naturalist.",
            "Use the full net on a block to let the creature go, or put it into an aquarium.",
            "It also catches the small land creatures a Specimen Jar takes. Use that net on an empty specimen jar to put the creature in, and an empty net on the jar to take it out again."
        );
        page(
            "armor_stand_48",
            new String[] { "@armor_stand" },
            "Armor Stand",
            "Right-click with a helmet, chestplate, leggings or boots to put it on the stand; right-click with an empty hand to take the top piece off. Breaking the stand drops everything on it."
        );
        page(
            "specimen_jar_66",
            new String[] { "@specimen_jar" },
            "Specimen Jar",
            "Right-click with a plant or an organic item to show it inside. Plants: any sapling, flower, mushroom, fern, crop, cactus, coral and so on. Organic items: anything a creature drops, such as bones, rotten flesh, feathers and leather, plus ordinary mob heads, eggs and jelly. Big heads do not fit: xenomorph heads, boss heads and trophies, the dragon head.",
            "The item is not used up. Big plants shrink to fit - two-tall ones too - and a spore blossom hangs from the lid. Right-click with an empty hand to empty the jar.",
            "Small creatures live in it too, playing their idle animations: vexes, allays, bees, silverfish, endermites, frogs, blazes, breezes, insects and lizards, and any land creature about the size of a rabbit or smaller that does not need water. Right-click one with an empty jar to catch it, or use a Specimen Net. Someone else's pet, a baby and a boss never fit.",
            "A jar holding a creature places with it inside. Sneak and right-click a block to let the creature go. A broken jar keeps its creature. Take one out of a placed jar with an empty Specimen Net."
        );
        page(
            "building_better_worlds_1_49",
            new String[] { "building_better_worlds_1" },
            "Building Better Worlds, Volume 1",
            "Basic Materials and Processing: ores and where to find them, smelting, alloys, the processing machines and material hazards.",
            "Every player is given a copy on joining. The Geologist colonist always sells it for 6 emeralds, and a lost copy crafts from a book and raw iron.",
            "Having it unlocks every recipe it describes in the recipe book."
        );
        // The workstation, its two tabs, and what it will not make for you.
        page(
            "electronics_workstation_54",
            new String[] { "electronics_workstation" },
            "Electronics Workstation",
            "- Pick an item, fill the storage, take the result. It builds every component underneath it from raw stock, and returns anything a recipe makes extra.",
            "- Electronics tab: components, the terminal, the machine block, the wiring tool and the resonator.",
            "- Generators tab: every generator and its parts (turbine, electric motor, photovoltaic array, thermal plate), the battery, charging hub and fuse panel.",
            "- Storage must already hold what the workstation cannot craft: raw stock, lithium blocks, redstone crystals and the like.",
            "- Draws no power."
        );
        page(
            "building_better_worlds_2_53",
            new String[] { "building_better_worlds_2" },
            "Building Better Worlds, Volume 2",
            "Electronics, Power, and You: the electrician and his workstation, silicon and latex, every component, generators, batteries and how the power grid carries both power and data.",
            "Not handed out on joining. The electrician colonist always sells it for 8 emeralds, mining camp foremen tend to keep one in their office, and electronics supply crates occasionally hold one. A lost copy crafts from a book and redstone.",
            "Having it unlocks every recipe it describes in the recipe book."
        );
        // The Machinist's Workbench, its two tabs, and what it will not make for you.
        page(
            "machinist_workbench_55",
            new String[] { "machinist_workbench" },
            "Machinist's Workbench",
            "- Pick a machine or an upgrade card, fill the storage, take the result. It crafts basic parts on the way: furnaces, smokers, blast furnaces, pistons, cauldrons, buckets, dispensers, grindstones, crafters, brewing stands, and nuggets and storage blocks from ingots.",
            "- Machines tab: the base edition of every machine. Faction editions come from the fabricator.",
            "- Upgrades tab: every upgrade card, machine cards first, then battery and hub cards, then sentry cards.",
            "- Storage must already hold what it cannot craft: machine blocks, desk terminals, electronics, tanks, canisters, industrial glass, plastic and the like.",
            "- The Machinist colonist's job site. Draws no power, and keeps its storage when broken."
        );
        page(
            "machinist_uniform_56",
            new String[] { "machinist_welding_mask", "machinist_coveralls", "machinist_coverall_legs" },
            "Machinist Uniform",
            "Worn by the Machinist colonist. Not obtainable by players."
        );
        // Volume 3: the Machinist sells it, junkyard machinists keep one, machine supply chests rarely hold one.
        page(
            "building_better_worlds_3_57",
            new String[] { "building_better_worlds_3" },
            "Building Better Worlds, Volume 3",
            "Machines of Industry: the Machinist and his workbench, every machine and what it makes or does, the chem line, the uranium processor, fabrication and blueprints, the cosmetic crafter, the quarry and every upgrade card.",
            "Not handed out on joining. The Machinist colonist always sells it for 10 emeralds, junkyard machinists keep one in their chests, and machine supply chests occasionally hold one. A lost copy crafts from a book and an iron ingot.",
            "Having it unlocks every recipe it describes in the recipe book."
        );
        // The Geology Table, its three jobs, and the Geologist's outfit.
        page(
            "geology_table_58",
            new String[] { "geology_table" },
            "Geology Table",
            "- Assaying: an ore block gives its own drop as if mined with Fortune III, never fewer than 2, plus at most one impurity a job - another ore, a gem, rarely a diamond. Works with any mod's ores.",
            "- Sieving: gravel and sand give flint, nuggets and silica, and now and then a geode.",
            "- Cracking: a geode gives amethyst and quartz, and rarely a gem.",
            "- No power. About ten seconds an ore. Hoppers and pipes feed it from the top and sides and empty it from the bottom.",
            "- The Geologist colonist's job site."
        );
        page(
            "geode_59",
            new String[] { "geode" },
            "Geode",
            "Found now and then by sieving gravel and sand at a Geology Table, and sold by the Geologist. Crack it open on the table for amethyst, quartz and a chance of a gem."
        );
        page(
            "geologist_uniform_60",
            new String[] { "geologist_hard_hat", "geologist_coat", "geologist_trousers" },
            "Geologist Uniform",
            "Worn by the Geologist colonist. Not obtainable by players."
        );
        // The Cryo Station, Frost Coating, and the Cryotech's outfit.
        page(
            "cryo_station_63",
            new String[] { "cryo_station" },
            "Cryo Station",
            "- Cryofluid: a powder snow bucket, or a water bucket and a Cryogel, make a Cryofluid bucket.",
            "- Cryogel: a slime ball makes a Cryogel - no blue ice needed.",
            "- Frost Coating: any melee weapon and a Cryogel coat the weapon for 100 hits.",
            "- No power, and by hand only: hoppers and pipes cannot use it, and the slots empty back to you when you close it. A quick way to the cold in a pinch; the press and vaporizer stay the way to make it in bulk.",
            "- The Cryotech colonist's job site."
        );
        page(
            "frost_coating_64",
            new String[] { "cryogel" },
            "Frost Coating",
            "Coat a melee weapon at a Cryo Station with one Cryogel. For 100 hits it deals 1.5x damage to mobs weak to cold - blazes, magma cubes, striders, the nether strain of xenomorph and most yautja - and every hit slows and chills, and puts out a burning mob. A mob at a fifth of its health or less may be frozen solid. Cold-immune mobs ignore it."
        );
        // The Cryotech's book.
        page(
            "the_cold_shoulder_65",
            new String[] { "the_cold_shoulder" },
            "The Cold Shoulder",
            "Cryogenics and You, by Victor Frey: making cryofluid and cryogel, building cryotanks, wiring the controller (fuel in the top, power in the back, conduit to the tank tops or bottoms), running costs, freezing and thaw times, what fits where, catching and releasing specimens, and frost coating.",
            "With avp_alien it adds a xenomorph appendix with every caste's tank size.",
            "Not handed out on joining. The Cryotech colonist sells it for 10 emeralds, and fuel supply chests rarely hold one. A lost copy crafts from a book and a Cryogel.",
            "Having it unlocks the cryo crafting recipes in the recipe book."
        );
        // The furniture catalogues: two volumes, the crafter's sets, all three editions together.
        page(
            "furnishing_better_worlds_61",
            new String[] { "furnishing_better_worlds_1", "furnishing_better_worlds_2" },
            "Furnishing Better Worlds",
            "The Cosmetic Crafter's furniture catalogue in two volumes, chapter by chapter in the crafter's own set order, with the Industrial, W-Y and USCM editions of every piece side by side and how to use anything that does something.",
            "Volume 1, Home and Habitat: laboratory, habitat, utility, kitchen, security, recreation and props. Volume 2, Science and Industry: botanical, genetics, virology, geology, specimens, supplies, armory, operations and engineering.",
            "Not handed out on joining. The Machinist colonist sells both for 8 emeralds each, and junkyard shipping containers sometimes hold one. A copy crafts from a book and yellow dye (Volume 1) or light blue dye (Volume 2)."
        );
        // The genetics manual.
        page(
            "building_better_life_62",
            new String[] { "building_better_life_1" },
            "Building Better Life, Volume 1",
            "A Field Manual of Applied Genesis, by Dr. Octavian Wilde: genes and inheritance, the gene reader and syringe, the Geneticist, genetic outposts, every gene machine step by step (and how to clear the ??? from a sample), mutations, defects, harvest genes, loot genes and self-infusion.",
            "With avp_alien it adds a chapter on the xenomorph and genes; with avp_predator, one on the yautja.",
            "Not handed out on joining. The Geneticist colonist sells it for 8 emeralds, and genetics supply chests rarely hold one. A lost copy crafts from a book and an empty gene tube.",
            "Having it unlocks the genetics crafting recipes in the recipe book."
        );
        BLibViewers.hide(
            () -> select(
                new String[] { "vaporizer_top", "canister_block", "latex_cauldron", "quarry_containment_field", "specimen_net_full" }
            ).stream().map(ItemStack::new).toList()
        );
        // Colonist uniforms are colonist-only, like a villager's profession look: no recipe, no creative tab, no drop,
        // and
        // hidden from the recipe viewers here.
        BLibViewers.hide(
            () -> select(
                new String[] {
                    "electrician_hard_hat",
                    "electrician_jacket",
                    "geneticist_goggles",
                    "geneticist_lab_coat",
                    "geneticist_coat_tails",
                    "machinist_welding_mask",
                    "machinist_coveralls",
                    "machinist_coverall_legs",
                    "geologist_hard_hat",
                    "geologist_coat",
                    "geologist_trousers",
                    "cryotech_goggles",
                    "cryotech_coat",
                    "cryotech_coat_tails" }
            ).stream().map(ItemStack::new).toList()
        );
    }

    private static void page(String key, String[] selectors, String title, String... text) {
        var lines = new ArrayList<Component>();
        lines.add(Component.literal(title).withStyle(ChatFormatting.BOLD));
        for (var line : text) {
            lines.add(Component.literal(line));
        }
        BLibViewers.registerInfo(
            new ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(NS, "info/" + key),
                () -> select(selectors).stream().map(ItemStack::new).toList(),
                List.copyOf(lines)
            )
        );
    }

    /** This mod's items matching the selectors, in selector order, each once. */
    static List<Item> select(String[] selectors) {
        var out = new LinkedHashSet<Item>();
        var excluded = new java.util.HashSet<String>();
        for (var s : selectors) {
            if (s.startsWith("!")) {
                excluded.add(s.substring(1));
            }
        }
        for (var s : selectors) {
            if (s.startsWith("!")) {
                continue;
            }
            if (s.startsWith("@")) {
                var id = s.substring(1);
                for (var name : new String[] { id, "wy_" + id, "uscm_" + id }) {
                    add(out, name, excluded);
                }
            } else if (s.startsWith("*") || s.endsWith("*")) {
                var prefix = s.endsWith("*") ? s.substring(0, s.length() - 1) : null;
                var suffix = s.startsWith("*") ? s.substring(1) : null;
                var matched = new ArrayList<String>();
                for (var key : BuiltInRegistries.ITEM.keySet()) {
                    if (!key.getNamespace().equals(NS)) {
                        continue;
                    }
                    var path = key.getPath();
                    if ((prefix == null || path.startsWith(prefix)) && (suffix == null || path.endsWith(suffix))) {
                        matched.add(path);
                    }
                }
                matched.sort(null);
                for (var name : matched) {
                    add(out, name, excluded);
                }
            } else {
                add(out, s, excluded);
            }
        }
        return List.copyOf(out);
    }

    private static void add(LinkedHashSet<Item> out, String name, java.util.Set<String> excluded) {
        if (excluded.contains(name)) {
            return;
        }
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(NS, name)).ifPresent(out::add);
    }
}
