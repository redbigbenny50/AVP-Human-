package com.human.fabric.data.lang.en_us.provider;

import com.human.common.registry.init.HumanBlocks;
import com.human.common.registry.init.block.CoreBlocks;
import com.human.common.registry.init.block.HumanCompositeBlocks;
import com.human.common.registry.init.block.HumanFerroaluminumBlocks;
import com.human.common.registry.init.block.HumanIndustrialConcreteBlocks;
import com.human.common.registry.init.block.HumanIndustrialGlassBlocks;
import com.human.common.registry.init.block.HumanPaddingBlocks;
import com.human.common.registry.init.block.HumanPlasticBlocks;
import com.human.common.registry.init.block.HumanSteelBlocks;
import com.human.common.registry.init.block.HumanTitaniumBlocks;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;
import net.minecraft.world.level.block.Block;

import java.util.Arrays;
import java.util.HashSet;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class EnUsBlockProvider {

    private static final HashSet<Block> TOUCHED_ENTRIES = new HashSet<>();

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        // Oct 24 - the Create converters. NeoForge-with-Create only, so this Fabric datagen cannot reach their holders;
        // their keys go in by name.
        builder.add("block.avp_human.steel_alternator", "Steel Alternator");
        builder.add("block.avp_human.steel_electric_gearbox", "Steel Electric Gearbox");
        builder.add("block.avp_human.wy_alternator", "Weyland-Yutani Alternator");
        builder.add("block.avp_human.wy_electric_gearbox", "Weyland-Yutani Electric Gearbox");
        builder.add("block.avp_human.uscm_alternator", "USCM Alternator");
        builder.add("block.avp_human.uscm_electric_gearbox", "USCM Electric Gearbox");
        builder.add("avp_human.create.electric_gearbox.speed", "Gearbox Speed");
        builder.add("avp_human.create.goggle.generating", "Generating: %s FE/t");
        builder.add("avp_human.create.goggle.drawing", "Drawing: %s FE/t");
        builder.add("avp_human.create.goggle.no_power", "No power");
        builder.add("gui.avp_human.converter.alternator", "ALTERNATOR");
        builder.add("gui.avp_human.converter.electric_gearbox", "ELECTRIC GEARBOX");
        builder.add("gui.avp_human.converter.cards", "CARDS");
        builder.add("gui.avp_human.converter.speed", "SPEED");
        builder.add("gui.avp_human.converter.load", "LOAD");
        builder.add("gui.avp_human.converter.output", "OUTPUT");
        builder.add("gui.avp_human.converter.buffer", "BUFFER");
        builder.add("gui.avp_human.converter.generating", "GENERATING");
        builder.add("gui.avp_human.converter.overstressed", "OVERSTRESSED");
        builder.add("gui.avp_human.converter.redstone_off", "REDSTONE OFF");
        builder.add("gui.avp_human.converter.stopped", "STOPPED");
        builder.add("gui.avp_human.converter.set_to", "SET TO");
        builder.add("gui.avp_human.converter.draw", "DRAW");
        builder.add("gui.avp_human.converter.supplies", "SUPPLIES");
        builder.add("gui.avp_human.converter.running", "RUNNING");
        builder.add("gui.avp_human.converter.no_power", "NO POWER");
        builder.add("gui.avp_human.converter.off", "OFF");
        builder.add("gui.avp_human.converter.set_on_front", "SET SPEED ON FRONT");
        addBlock(builder, HumanBlocks.BLUEPRINT_BLOCK, "Blueprint Table");
        addBlock(builder, HumanBlocks.CABLE, "Cable");
        addBlock(builder, HumanBlocks.CRYOCONDUIT, "Cryoconduit");
        addBlock(builder, HumanBlocks.CRYOTANK, "Cryotank");
        addBlock(builder, com.human.common.registry.init.HumanAquarium.AQUARIUM_TANK, "Aquarium Tank");
        // Nov 29 - the human head (the wall head uses this name too).
        addBlock(builder, com.human.common.registry.init.HumanHeads.HUMAN_HEAD, "Human Head");
        builder.add("info.avp_human.human_head.title", "Human Head");
        builder.add(
            "info.avp_human.human_head.drop",
            "Colonists, marines and W-Y soldiers drop their head, with their own face and hair, 2.5% of the time when a player kills them, or 30% on a melee kill with a Trophy Hunter weapon."
        );
        builder.add(
            "info.avp_human.human_head.use",
            "Place it on the floor or a wall, or wear it. Cook it in a furnace or blast furnace into a Skeleton Skull."
        );
        builder.add("message.avp_human.aquarium.full_fish", "The tank is full - it holds %s fish");
        builder.add("message.avp_human.aquarium.full_decor", "The tank floor is full - it holds %s decorations");
        builder.add("container.avp_human.aquarium", "Aquarium  %sx%sx%s");
        builder.add("container.avp_human.aquarium.decorations", "Decorations");
        builder.add("container.avp_human.aquarium.fish", "Fish");
        builder.add("message.avp_human.aquarium.too_small", "This creature needs a tank at least %s blocks long");
        builder.add("message.avp_human.aquarium.too_big", "This creature is too big for any aquarium");
        builder.add("item.avp_human.specimen_net", "Specimen Net");
        builder.add("item.avp_human.specimen_net_full", "Full Specimen Net");
        builder.add("tooltip.avp_human.specimen_net.holds", "Holds: %s");
        builder.add("tooltip.avp_human.specimen_net.empty", "Use on a sea creature to catch it");
        builder.add("tooltip.avp_human.specimen_net.release", "Use on a block to let it go, or on an aquarium to put it in");
        addBlock(builder, HumanBlocks.CRYOTUBE_CONTROLLER, "Cryotube Controller");
        addBlock(builder, HumanBlocks.STEEL_CRYOTUBE_CONTROLLER, "Steel Cryotube Controller");
        addBlock(builder, HumanBlocks.WY_CRYOTUBE_CONTROLLER, "Weyland-Yutani Cryotube Controller");
        addBlock(builder, HumanBlocks.USCM_CRYOTUBE_CONTROLLER, "USCM Cryotube Controller");
        addBlock(builder, HumanBlocks.REDSTONE_GENERATOR, "Redstone Generator");
        addBlock(builder, HumanBlocks.DESK_TERMINAL_BLOCK, "Desk Terminal");
        addBlock(builder, HumanBlocks.RESONATOR_BLOCK, "Resonator");
        addBlock(builder, HumanBlocks.AMMO_CHEST, "Ammo Chest");
        addBlock(builder, HumanBlocks.SENTRY_TURRET, "Sentry Turret");
        addBlock(builder, CoreBlocks.ASH_BLOCK, "Ash Block");
        addBlock(builder, HumanBlocks.NUKE_BLOCK, "Nuke Block");
        addBlock(builder, CoreBlocks.TRINITITE_BLOCK, "Block of Trinitite");
        addBlock(builder, CoreBlocks.ALUMINUM_BLOCK, "Block of Aluminum");
        addBlock(builder, CoreBlocks.AUTUNITE_BLOCK, "Autunite Block");
        addBlock(builder, CoreBlocks.AUTUNITE_ORE, "Autunite Ore");
        addBlock(builder, CoreBlocks.BAUXITE_ORE, "Bauxite Ore");
        addBlock(builder, CoreBlocks.BRASS_BLOCK, "Block of Brass");
        addBlock(builder, HumanFerroaluminumBlocks.CHISELED_FERROALUMINUM, "Chiseled Ferroaluminum");
        addBlock(builder, HumanSteelBlocks.CHISELED_STEEL, "Chiseled Steel");
        addBlock(builder, HumanTitaniumBlocks.CHISELED_TITANIUM, "Chiseled Titanium");
        addBlock(builder, HumanFerroaluminumBlocks.CUT_FERROALUMINUM, "Cut Ferroaluminum");
        addBlock(builder, HumanFerroaluminumBlocks.CUT_FERROALUMINUM_SLAB, "Cut Ferroaluminum Slab");
        addBlock(builder, HumanFerroaluminumBlocks.CUT_FERROALUMINUM_STAIRS, "Cut Ferroaluminum Stairs");
        addBlock(builder, HumanSteelBlocks.CUT_STEEL, "Cut Steel");
        addBlock(builder, HumanSteelBlocks.CUT_STEEL_SLAB, "Cut Steel Slab");
        addBlock(builder, HumanSteelBlocks.CUT_STEEL_STAIRS, "Cut Steel Stairs");
        addBlock(builder, HumanTitaniumBlocks.CUT_TITANIUM, "Cut Titanium");
        addBlock(builder, HumanTitaniumBlocks.CUT_TITANIUM_SLAB, "Cut Titanium Slab");
        addBlock(builder, HumanTitaniumBlocks.CUT_TITANIUM_STAIRS, "Cut Titanium Stairs");
        addBlock(builder, CoreBlocks.DEEPSLATE_TITANIUM_ORE, "Deepslate Titanium Ore");
        addBlock(builder, CoreBlocks.DEEPSLATE_ZINC_ORE, "Deepslate Zinc Ore");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_BLOCK, "Block of Ferroaluminum");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_BUTTON, "Ferroaluminum Button");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_CHAIN_FENCE, "Ferroaluminum Chain Fence");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_COLUMN, "Ferroaluminum Column");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_DOOR, "Ferroaluminum Door");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING, "Ferroaluminum Fastened Siding");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING, "Ferroaluminum Fastened Standing");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_GRATE, "Ferroaluminum Grate");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_PRESSURE_PLATE, "Ferroaluminum Pressure Plate");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_PLATING, "Ferroaluminum Plating");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_SIDING, "Ferroaluminum Siding");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_STANDING, "Ferroaluminum Standing");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_TRAP_DOOR, "Ferroaluminum Trapdoor");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_TREAD, "Ferroaluminum Tread");
        addBlock(builder, CoreBlocks.GALENA_ORE, "Galena Ore");
        addBlock(builder, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS, "Industrial Glass");
        addBlock(builder, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_PANE, "Industrial Glass Pane");
        addBlock(builder, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_DOOR, "Industrial Glass Door");
        addBlock(builder, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_TRAP_DOOR, "Industrial Glass Trap Door");
        addBlock(builder, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_SLAB, "Industrial Glass Slab");
        addBlock(builder, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_STAIRS, "Industrial Glass Stairs");
        addBlock(builder, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_WALL, "Industrial Glass Wall");
        addBlock(builder, CoreBlocks.LEAD_BLOCK, "Block of Lead");
        addBlock(builder, HumanBlocks.LEAD_CHEST, "Lead Chest");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING_SLAB, "Ferroaluminum Fastened Standing Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING_STAIRS, "Ferroaluminum Fastened Standing Stairs");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_GRATE_SLAB, "Ferroaluminum Grate Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_GRATE_STAIRS, "Ferroaluminum Grate Stairs");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_PLATING_SLAB, "Ferroaluminum Plating Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_PLATING_STAIRS, "Ferroaluminum Plating Stairs");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_STANDING_SLAB, "Ferroaluminum Standing Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_STANDING_STAIRS, "Ferroaluminum Standing Stairs");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_TREAD_SLAB, "Ferroaluminum Tread Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_TREAD_STAIRS, "Ferroaluminum Tread Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_FASTENED_STANDING_SLAB, "Steel Fastened Standing Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_FASTENED_STANDING_STAIRS, "Steel Fastened Standing Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_GRATE_SLAB, "Steel Grate Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_GRATE_STAIRS, "Steel Grate Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_PLATING_SLAB, "Steel Plating Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_PLATING_STAIRS, "Steel Plating Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_TREAD_SLAB, "Steel Tread Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_TREAD_STAIRS, "Steel Tread Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING_SLAB, "Titanium Fastened Standing Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING_STAIRS, "Titanium Fastened Standing Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_GRATE_SLAB, "Titanium Grate Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_GRATE_STAIRS, "Titanium Grate Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_PLATING_SLAB, "Titanium Plating Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_PLATING_STAIRS, "Titanium Plating Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_TREAD_SLAB, "Titanium Tread Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_TREAD_STAIRS, "Titanium Tread Stairs");

        HumanBlocks.DYE_COLOR_TO_CONCRETE_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Concrete Slab")
        );
        HumanBlocks.DYE_COLOR_TO_CONCRETE_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Concrete Stairs")
        );

        HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Concrete")
        );
        HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Concrete Slab")
        );
        HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Concrete Stairs")
        );
        HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE_WALL.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Concrete Wall")
        );
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Glass")
        );
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_PANE.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Glass Pane")
        );
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Glass Stairs")
        );
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Glass Slab")
        );
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_DOOR.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Glass Door")
        );
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_TRAP_DOOR.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Glass Trap Door")
        );
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_WALL.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Industrial Glass Wall")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC_WALL.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Plastic Wall")
        );

        addBlock(builder, CoreBlocks.LITHIUM_BLOCK, "Block of Lithium");
        addBlock(builder, CoreBlocks.LITHIUM_ORE, "Lithium Ore");
        addBlock(builder, CoreBlocks.MONAZITE_ORE, "Monazite Ore");

        HumanPaddingBlocks.DYE_COLOR_TO_PADDING.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Padding")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_PADDING_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Padding Slab")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_PADDING_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Padding Stairs")
        );

        HumanPaddingBlocks.DYE_COLOR_TO_PANEL_PADDING.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Panel Padding")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_PANEL_PADDING_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Panel Padding Slab")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_PANEL_PADDING_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Panel Padding Stairs")
        );

        HumanPaddingBlocks.DYE_COLOR_TO_PIPE_PADDING.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Pipe Padding")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_PIPE_PADDING_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Pipe Padding Slab")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_PIPE_PADDING_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Pipe Padding Stairs")
        );

        HumanPaddingBlocks.DYE_COLOR_TO_TILE_PADDING.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Tile Padding")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_TILE_PADDING_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Tile Padding Slab")
        );
        HumanPaddingBlocks.DYE_COLOR_TO_TILE_PADDING_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Tile Padding Stairs")
        );

        HumanPlasticBlocks.DYE_COLOR_TO_CUT_PLASTIC.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Cut Plastic")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_CUT_PLASTIC_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Cut Plastic Slab")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_CUT_PLASTIC_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Cut Plastic Stairs")
        );

        HumanPlasticBlocks.DYE_COLOR_TO_FRAMED_PLASTIC.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Framed Plastic")
        );

        HumanPlasticBlocks.DYE_COLOR_TO_PITTED_PLASTIC.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Pitted Plastic")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_PITTED_PLASTIC_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Pitted Plastic Slab")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_PITTED_PLASTIC_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Pitted Plastic Stairs")
        );

        HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Plastic")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Plastic Slab")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Plastic Stairs")
        );

        HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC_GRATE.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Plastic Grate")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC_GRATE_SLAB.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Plastic Grate Slab")
        );
        HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC_GRATE_STAIRS.forEach(
            (key, value) -> addBlock(builder, value, format(key.getName()) + " Plastic Grate Stairs")
        );

        addBlock(builder, HumanPlasticBlocks.AISLE_HAZARD_PLASTIC, "Aisle Hazard Plastic");
        addBlock(builder, HumanPlasticBlocks.AISLE_HAZARD_PLASTIC_STAIRS, "Aisle Hazard Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.AISLE_HAZARD_PLASTIC_SLAB, "Aisle Hazard Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.AISLE_HAZARD_PLASTIC_WALL, "Aisle Hazard Plastic Wall");

        addBlock(builder, HumanPlasticBlocks.ALIEN_HAZARD_PLASTIC, "Alien Hazard Plastic");
        addBlock(builder, HumanPlasticBlocks.ALIEN_HAZARD_PLASTIC_STAIRS, "Alien Hazard Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.ALIEN_HAZARD_PLASTIC_SLAB, "Alien Hazard Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.ALIEN_HAZARD_PLASTIC_WALL, "Alien Hazard Plastic Wall");

        addBlock(builder, HumanPlasticBlocks.FIRE_HAZARD_PLASTIC, "Fire Hazard Plastic");
        addBlock(builder, HumanPlasticBlocks.FIRE_HAZARD_PLASTIC_STAIRS, "Fire Hazard Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.FIRE_HAZARD_PLASTIC_SLAB, "Fire Hazard Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.FIRE_HAZARD_PLASTIC_WALL, "Fire Hazard Plastic Wall");

        addBlock(builder, HumanPlasticBlocks.HAZARD_PLASTIC, "Hazard Plastic");
        addBlock(builder, HumanPlasticBlocks.HAZARD_PLASTIC_STAIRS, "Hazard Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.HAZARD_PLASTIC_SLAB, "Hazard Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.HAZARD_PLASTIC_WALL, "Hazard Plastic Wall");

        addBlock(builder, HumanPlasticBlocks.MACHINE_HAZARD_PLASTIC, "Machine Hazard Plastic");
        addBlock(builder, HumanPlasticBlocks.MACHINE_HAZARD_PLASTIC_STAIRS, "Machine Hazard Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.MACHINE_HAZARD_PLASTIC_SLAB, "Machine Hazard Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.MACHINE_HAZARD_PLASTIC_WALL, "Machine Hazard Plastic Wall");

        addBlock(builder, HumanPlasticBlocks.RADIATION_HAZARD_PLASTIC, "Radiation Hazard Plastic");
        addBlock(builder, HumanPlasticBlocks.RADIATION_HAZARD_PLASTIC_STAIRS, "Radiation Hazard Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.RADIATION_HAZARD_PLASTIC_SLAB, "Radiation Hazard Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.RADIATION_HAZARD_PLASTIC_WALL, "Radiation Hazard Plastic Wall");

        addBlock(builder, HumanPlasticBlocks.SAFETY_PLASTIC, "Safety Plastic");
        addBlock(builder, HumanPlasticBlocks.SAFETY_PLASTIC_STAIRS, "Safety Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.SAFETY_PLASTIC_SLAB, "Safety Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.SAFETY_PLASTIC_WALL, "Safety Plastic Wall");

        addBlock(builder, HumanPlasticBlocks.TRAFFIC_HAZARD_PLASTIC, "Traffic Hazard Plastic");
        addBlock(builder, HumanPlasticBlocks.TRAFFIC_HAZARD_PLASTIC_STAIRS, "Traffic Hazard Plastic Stairs");
        addBlock(builder, HumanPlasticBlocks.TRAFFIC_HAZARD_PLASTIC_SLAB, "Traffic Hazard Plastic Slab");
        addBlock(builder, HumanPlasticBlocks.TRAFFIC_HAZARD_PLASTIC_WALL, "Traffic Hazard Plastic Wall");

        addBlock(builder, CoreBlocks.RAW_BAUXITE_BLOCK, "Block of Raw Bauxite");
        addBlock(builder, CoreBlocks.RAW_GALENA_BLOCK, "Block of Raw Galena");
        addBlock(builder, CoreBlocks.RAW_MONAZITE_BLOCK, "Block of Raw Monazite");
        addBlock(builder, CoreBlocks.SILICON_BLOCK, "Block of Silicon");
        addBlock(builder, CoreBlocks.RAW_TITANIUM_BLOCK, "Block of Raw Titanium");
        addBlock(builder, CoreBlocks.RAW_ZINC_BLOCK, "Block of Raw Zinc");
        addBlock(builder, HumanBlocks.RAZOR_WIRE, "Razor Wire");
        addBlock(builder, CoreBlocks.SILICA_GRAVEL, "Silica Gravel");
        addBlock(builder, HumanSteelBlocks.STEEL_BARS, "Steel Bars");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.STEEL_CHAIN, "Steel Chain");
        // [stated] Oct 23 - metal signs.
        // Only the standing and ceiling-hanging signs are named: vanilla's wall and wall-hanging sign blocks answer
        // with
        // their item's (the standing sign's) translation key, so naming them too is a duplicate key and datagen fails.
        addBlock(builder, com.human.common.registry.init.HumanSigns.STEEL.sign(), "Steel Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.STEEL.hangingSign(), "Steel Hanging Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.TITANIUM.sign(), "Titanium Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.TITANIUM.hangingSign(), "Titanium Hanging Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.FERROALUMINUM.sign(), "Ferroaluminum Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.FERROALUMINUM.hangingSign(), "Ferroaluminum Hanging Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.ALUMINUM.sign(), "Aluminum Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.ALUMINUM.hangingSign(), "Aluminum Hanging Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.COMPOSITE.sign(), "Composite Sign");
        addBlock(builder, com.human.common.registry.init.HumanSigns.COMPOSITE.hangingSign(), "Composite Hanging Sign");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.STEEL_LADDER, "Steel Ladder");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.TITANIUM_BARS, "Titanium Bars");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.TITANIUM_CHAIN, "Titanium Chain");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.TITANIUM_LADDER, "Titanium Ladder");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_BARS, "Ferroaluminum Bars");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_CHAIN, "Ferroaluminum Chain");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_LADDER, "Ferroaluminum Ladder");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_BARS, "Aluminum Bars");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_CHAIN, "Aluminum Chain");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_LADDER, "Aluminum Ladder");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_BARS, "Composite Bars");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_CHAIN, "Composite Chain");
        addBlock(builder, com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_LADDER, "Composite Ladder");
        addBlock(builder, HumanSteelBlocks.STEEL_BLOCK, "Block of Steel");
        addBlock(builder, HumanSteelBlocks.STEEL_BUTTON, "Steel Button");
        addBlock(builder, HumanSteelBlocks.STEEL_CHAIN_FENCE, "Steel Chain Fence");
        addBlock(builder, HumanSteelBlocks.STEEL_COLUMN, "Steel Column");
        addBlock(builder, HumanSteelBlocks.STEEL_DOOR, "Steel Door");
        addBlock(builder, HumanSteelBlocks.STEEL_FASTENED_SIDING, "Steel Fastened Siding");
        addBlock(builder, HumanSteelBlocks.STEEL_FASTENED_STANDING, "Steel Fastened Standing");
        addBlock(builder, HumanSteelBlocks.STEEL_GRATE, "Steel Grate");
        addBlock(builder, HumanSteelBlocks.STEEL_PRESSURE_PLATE, "Steel Pressure Plate");
        addBlock(builder, HumanSteelBlocks.STEEL_PLATING, "Steel Plating");
        addBlock(builder, HumanSteelBlocks.STEEL_SIDING, "Steel Siding");
        addBlock(builder, HumanSteelBlocks.STEEL_STANDING, "Steel Standing");
        addBlock(builder, HumanSteelBlocks.STEEL_TRAP_DOOR, "Steel Trapdoor");
        addBlock(builder, HumanSteelBlocks.STEEL_TREAD, "Steel Tread");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_BLOCK, "Block of Titanium");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_BUTTON, "Titanium Button");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_CHAIN_FENCE, "Titanium Chain Fence");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_COLUMN, "Titanium Column");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_DOOR, "Titanium Door");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING, "Titanium Fastened Siding");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING, "Titanium Fastened Standing");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_GRATE, "Titanium Grate");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_PRESSURE_PLATE, "Titanium Pressure Plate");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_PLATING, "Titanium Plating");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_SIDING, "Titanium Siding");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_STANDING, "Titanium Standing");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_TRAP_DOOR, "Titanium Trapdoor");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_TREAD, "Titanium Tread");
        addBlock(builder, CoreBlocks.URANIUM_BLOCK, "Block of Uranium");
        addBlock(builder, CoreBlocks.ZINC_BLOCK, "Block of Zinc");
        addBlock(builder, CoreBlocks.ZINC_ORE, "Zinc Ore");
        addBlock(builder, HumanBlocks.INDUSTRIAL_FURNACE, "Industrial Furnace");
        addBlock(builder, HumanBlocks.BATTERY, "Battery");
        addBlock(builder, HumanBlocks.CHARGING_HUB, "Charging Hub");
        addBlock(builder, HumanBlocks.MACHINE_BLOCK, "Machine Block");
        addBlock(builder, HumanBlocks.ELECTRIC_FURNACE, "Electric Furnace");
        addBlock(builder, HumanBlocks.ELECTRIC_SMOKER, "Electric Smoker");
        addBlock(builder, HumanBlocks.ELECTRIC_BLAST_FURNACE, "Electric Blast Furnace");
        addBlock(builder, HumanBlocks.ELECTRIC_INDUSTRIAL_FURNACE, "Electric Industrial Furnace");
        addBlock(builder, HumanBlocks.ELECTRIC_GRINDER, "Electric Grinder");
        addBlock(builder, HumanBlocks.FUSE_PANEL, "Fuse Panel");
        addBlock(builder, HumanBlocks.FLUID_PIPE, "Fluid Pipe");
        addBlock(builder, HumanBlocks.ITEM_PIPE, "Item Pipe");
        addBlock(builder, HumanBlocks.ELECTRIC_PRESS, "Electric Press");
        addBlock(builder, HumanBlocks.ELECTRIC_HYDRATOR, "Electric Hydrator");
        addBlock(builder, HumanBlocks.ELECTRIC_FREEZER, "Electric Freezer");
        // [stated] Nov 12 - the Uranium Processor and its faction editions.
        addBlock(builder, com.human.common.registry.init.HumanUraniumProcessor.URANIUM_PROCESSOR, "Uranium Processor");
        addBlock(builder, com.human.common.registry.init.HumanUraniumProcessor.WY_URANIUM_PROCESSOR, "Weyland-Yutani Uranium Processor");
        addBlock(builder, com.human.common.registry.init.HumanUraniumProcessor.USCM_URANIUM_PROCESSOR, "USCM Uranium Processor");
        addBlock(builder, HumanBlocks.ELECTRONICS_WORKSTATION, "Electronics Workstation");
        addBlock(builder, com.human.common.registry.init.HumanMachinist.WORKBENCH, "Machinist's Workbench");
        addBlock(builder, com.human.common.registry.init.HumanGeologist.TABLE, "Geology Table");
        addBlock(builder, com.human.common.registry.init.HumanCryotech.STATION, "Cryo Station");
        addBlock(builder, HumanBlocks.CANISTER_BLOCK, "Canister");
        addBlock(builder, HumanBlocks.STEEL_FLUID_TANK, "Steel Fluid Tank");
        addBlock(builder, HumanBlocks.FERROALUMINUM_FLUID_TANK, "Ferroaluminum Fluid Tank");
        addBlock(builder, HumanBlocks.ALUMINUM_FLUID_TANK, "Aluminum Fluid Tank");
        addBlock(builder, HumanBlocks.TITANIUM_FLUID_TANK, "Titanium Fluid Tank");
        addBlock(builder, HumanBlocks.WY_FLUID_TANK, "Weyland-Yutani Fluid Tank");
        addBlock(builder, HumanBlocks.USCM_FLUID_TANK, "USCM Fluid Tank");
        // [stated] Oct 20 - renamed so nobody takes it for a real generator (id unchanged).
        addBlock(builder, HumanBlocks.INFINITE_POWER_GENERATOR, "Creative Generator");
        addBlock(builder, com.human.common.registry.init.HumanCreativeBlocks.CREATIVE_BATTERY, "Creative Battery");
        addBlock(builder, com.human.common.registry.init.HumanCreativeBlocks.CREATIVE_FLUID_TANK, "Creative Fluid Tank");
        addBlock(builder, CoreBlocks.LATEX_BLOCK, "Latex Block");
        addBlock(builder, CoreBlocks.KELP_BLOCK, "Kelp Block");
        addBlock(builder, CoreBlocks.LATEX_CAULDRON, "Latex Cauldron");
        addBlock(builder, CoreBlocks.LATEX_TAP, "Latex Tap");
        addBlock(builder, CoreBlocks.RUBBER_BLOCK, "Rubber Block");
        addBlock(builder, HumanBlocks.HYDROELECTRIC_GENERATOR, "Hydroelectric Generator");
        addBlock(builder, HumanBlocks.SOLAR_PANEL, "Solar Panel");
        addBlock(builder, HumanBlocks.THERMOELECTRIC_GENERATOR, "Thermoelectric Generator");
        addBlock(builder, HumanBlocks.AEROKINETIC_GENERATOR, "AeroKinetic Generator");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_SLAB, "Ferroaluminum Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_STAIRS, "Ferroaluminum Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_SLAB, "Steel Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_STAIRS, "Steel Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_SLAB, "Titanium Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_STAIRS, "Titanium Stairs");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_SIDING_SLAB, "Ferroaluminum Siding Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_SIDING_STAIRS, "Ferroaluminum Siding Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_SIDING_SLAB, "Steel Siding Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_SIDING_STAIRS, "Steel Siding Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_SIDING_SLAB, "Titanium Siding Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_SIDING_STAIRS, "Titanium Siding Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_STANDING_SLAB, "Steel Standing Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_STANDING_STAIRS, "Steel Standing Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_STANDING_SLAB, "Titanium Standing Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_STANDING_STAIRS, "Titanium Standing Stairs");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING_SLAB, "Ferroaluminum Fastened Siding Slab");
        addBlock(builder, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING_STAIRS, "Ferroaluminum Fastened Siding Stairs");
        addBlock(builder, HumanSteelBlocks.STEEL_FASTENED_SIDING_SLAB, "Steel Fastened Siding Slab");
        addBlock(builder, HumanSteelBlocks.STEEL_FASTENED_SIDING_STAIRS, "Steel Fastened Siding Stairs");

        addBlock(builder, HumanCompositeBlocks.CHISELED_COMPOSITE, "Chiseled Composite");
        addBlock(builder, HumanCompositeBlocks.CUT_COMPOSITE, "Cut Composite");
        addBlock(builder, HumanCompositeBlocks.CUT_COMPOSITE_SLAB, "Cut Composite Slab");
        addBlock(builder, HumanCompositeBlocks.CUT_COMPOSITE_STAIRS, "Cut Composite Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING_SLAB, "Composite Fastened Standing Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING_STAIRS, "Composite Fastened Standing Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_GRATE_SLAB, "Composite Grate Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_GRATE_STAIRS, "Composite Grate Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_PLATING_SLAB, "Composite Plating Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_PLATING_STAIRS, "Composite Plating Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_TREAD_SLAB, "Composite Tread Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_TREAD_STAIRS, "Composite Tread Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_BLOCK, "Block of Composite");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_BUTTON, "Composite Button");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_CHAIN_FENCE, "Composite Chain Fence");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_COLUMN, "Composite Column");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_DOOR, "Composite Door");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING, "Composite Fastened Siding");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING, "Composite Fastened Standing");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_GRATE, "Composite Grate");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_PRESSURE_PLATE, "Composite Pressure Plate");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_PLATING, "Composite Plating");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_SIDING, "Composite Siding");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_STANDING, "Composite Standing");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_TRAP_DOOR, "Composite Trapdoor");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_TREAD, "Composite Tread");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_SLAB, "Composite Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_STAIRS, "Composite Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_SIDING_SLAB, "Composite Siding Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_SIDING_STAIRS, "Composite Siding Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_STANDING_SLAB, "Composite Standing Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_STANDING_STAIRS, "Composite Standing Stairs");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING_SLAB, "Composite Fastened Siding Slab");
        addBlock(builder, HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING_STAIRS, "Composite Fastened Siding Stairs");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING_SLAB, "Titanium Fastened Siding Slab");
        addBlock(builder, HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING_STAIRS, "Titanium Fastened Siding Stairs");
        // [stated] Sep 28 - the USCM base set; names live beside the blocks in HumanUscmBlocks.
        com.human.common.registry.init.block.HumanUscmBlocks.ENGLISH_NAMES.forEach((block, name) -> addBlock(builder, block, name));
        // [stated] Oct 20 - the W-Y building set; names live beside the blocks in HumanWyBlocks.
        com.human.common.registry.init.block.HumanWyBlocks.ENGLISH_NAMES.forEach((block, name) -> addBlock(builder, block, name));
        // [stated] Oct 30 - the W-Y and USCM slabs, stairs and walls.
        com.human.common.registry.init.block.HumanWyBlocks.SHAPES.forEach(shape -> addBlock(builder, shape.block(), shape.name()));
        com.human.common.registry.init.block.HumanUscmBlocks.SHAPES.forEach(shape -> addBlock(builder, shape.block(), shape.name()));
    };

    private static void addBlock(
        FabricLanguageProvider.TranslationBuilder translationBuilder,
        Supplier<? extends Block> blockSupplier,
        String value
    ) {
        addBlock(translationBuilder, blockSupplier.get(), value);
    }

    private static void addBlock(FabricLanguageProvider.TranslationBuilder translationBuilder, Block block, String value) {
        TOUCHED_ENTRIES.add(block);
        translationBuilder.add(block, value);
    }

    private static String format(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return String.join(" ", Arrays.stream(input.split("_")).map(EnUsBlockProvider::capitalize).toList());
    }

    private static String capitalize(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return input.substring(0, 1).toUpperCase() + input.substring(1);
    }
}
