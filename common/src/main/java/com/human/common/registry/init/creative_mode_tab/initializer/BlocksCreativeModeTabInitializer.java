package com.human.common.registry.init.creative_mode_tab.initializer;

import com.human.common.registry.init.HumanBlocks;
import com.human.common.registry.init.block.CoreBlocks;
import com.human.common.registry.init.block.HumanCompositeBlocks;
import com.human.common.registry.init.block.HumanFerroaluminumBlocks;
import com.human.common.registry.init.block.HumanIndustrialGlassBlocks;
import com.human.common.registry.init.block.HumanSteelBlocks;
import com.human.common.registry.init.block.HumanTitaniumBlocks;
import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

public class BlocksCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER = output -> {
        // Worldgen (natural) blocks
        CreativeModeTabUtil.accept(output, CoreBlocks.AUTUNITE_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.BAUXITE_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.DEEPSLATE_ZINC_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.GALENA_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.LITHIUM_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.LITHIUM_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.MONAZITE_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.SILICA_GRAVEL);
        CreativeModeTabUtil.accept(output, CoreBlocks.DEEPSLATE_TITANIUM_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.ZINC_ORE.get());
        CreativeModeTabUtil.accept(output, CoreBlocks.AUTUNITE_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.RAW_BAUXITE_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.RAW_GALENA_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.RAW_MONAZITE_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.SILICON_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.RAW_TITANIUM_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.RAW_ZINC_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.TRINITITE_BLOCK);

        // Unnatural blocks (Metals, machines, etc.)
        // Aluminum
        CreativeModeTabUtil.accept(output, CoreBlocks.ALUMINUM_BLOCK);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_BARS);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_CHAIN);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_LADDER);

        // Brass
        CreativeModeTabUtil.accept(output, CoreBlocks.BRASS_BLOCK);

        // Industrial Glass
        CreativeModeTabUtil.accept(output, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_DOOR);
        CreativeModeTabUtil.accept(output, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_TRAP_DOOR);
        CreativeModeTabUtil.accept(output, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_SLAB);
        CreativeModeTabUtil.accept(output, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_STAIRS);
        CreativeModeTabUtil.accept(output, HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_WALL);

        // Ferroaluminum
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_BLOCK);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_CHAIN_FENCE);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_BARS);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_CHAIN);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_LADDER);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.CHISELED_FERROALUMINUM);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.CUT_FERROALUMINUM);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.CUT_FERROALUMINUM_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.CUT_FERROALUMINUM_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_BUTTON);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_COLUMN);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_DOOR);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_GRATE);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_GRATE_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_GRATE_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_PLATING);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_PLATING_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_PLATING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_PRESSURE_PLATE);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_SIDING);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_STANDING);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_TRAP_DOOR);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_TREAD);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_TREAD_SLAB);
        CreativeModeTabUtil.accept(output, HumanFerroaluminumBlocks.FERROALUMINUM_TREAD_STAIRS);

        // Steel
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_BLOCK);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_BARS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_CHAIN_FENCE);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.STEEL_CHAIN);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.STEEL_LADDER);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.CHISELED_STEEL);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.CUT_STEEL);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.CUT_STEEL_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.CUT_STEEL_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_BUTTON);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_COLUMN);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_DOOR);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_FASTENED_SIDING);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_FASTENED_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_FASTENED_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_FASTENED_STANDING);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_FASTENED_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_FASTENED_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_GRATE);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_GRATE_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_GRATE_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_PLATING);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_PLATING_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_PLATING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_PRESSURE_PLATE);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_SIDING);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_STANDING);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_TRAP_DOOR);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_TREAD);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_TREAD_SLAB);
        CreativeModeTabUtil.accept(output, HumanSteelBlocks.STEEL_TREAD_STAIRS);

        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_BLOCK);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_CHAIN_FENCE);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_BARS);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_CHAIN);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_LADDER);
        // [stated] Oct 23 - the metal signs, each metal's sign then its hanging sign.
        for (var set : com.human.common.registry.init.HumanSigns.all()) {
            CreativeModeTabUtil.accept(output, set.signItem());
            CreativeModeTabUtil.accept(output, set.hangingSignItem());
        }
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.CHISELED_COMPOSITE);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.CUT_COMPOSITE);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.CUT_COMPOSITE_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.CUT_COMPOSITE_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_BUTTON);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_COLUMN);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_DOOR);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_GRATE);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_GRATE_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_GRATE_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_PLATING);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_PLATING_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_PLATING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_PRESSURE_PLATE);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_SIDING);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_STANDING);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_TRAP_DOOR);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_TREAD);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_TREAD_SLAB);
        CreativeModeTabUtil.accept(output, HumanCompositeBlocks.COMPOSITE_TREAD_STAIRS);

        // Titanium
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_BLOCK);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_CHAIN_FENCE);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.TITANIUM_BARS);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.TITANIUM_CHAIN);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMetalFixtures.TITANIUM_LADDER);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.CHISELED_TITANIUM);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.CUT_TITANIUM);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.CUT_TITANIUM_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.CUT_TITANIUM_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_BUTTON);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_COLUMN);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_DOOR);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_GRATE);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_GRATE_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_GRATE_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_PLATING);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_PLATING_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_PLATING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_PRESSURE_PLATE);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_SIDING);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_SIDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_SIDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_STANDING);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_STANDING_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_STANDING_STAIRS);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_TRAP_DOOR);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_TREAD);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_TREAD_SLAB);
        CreativeModeTabUtil.accept(output, HumanTitaniumBlocks.TITANIUM_TREAD_STAIRS);

        // Uranium and Zinc
        CreativeModeTabUtil.accept(output, CoreBlocks.URANIUM_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.ZINC_BLOCK);

        // Miscellaneous
        CreativeModeTabUtil.accept(output, HumanBlocks.NUKE_BLOCK);
        CreativeModeTabUtil.accept(output, HumanBlocks.SENTRY_TURRET);
        CreativeModeTabUtil.accept(output, CoreBlocks.ASH_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.LEAD_BLOCK);
        CreativeModeTabUtil.accept(output, HumanBlocks.LEAD_CHEST);
        CreativeModeTabUtil.accept(output, HumanBlocks.RAZOR_WIRE);
        CreativeModeTabUtil.accept(output, HumanBlocks.BLUEPRINT_BLOCK);
        CreativeModeTabUtil.accept(output, HumanBlocks.REDSTONE_GENERATOR);
        CreativeModeTabUtil.accept(output, HumanBlocks.INDUSTRIAL_FURNACE);
        CreativeModeTabUtil.accept(output, HumanBlocks.INFINITE_POWER_GENERATOR);
        CreativeModeTabUtil.accept(output, CoreBlocks.LATEX_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.KELP_BLOCK);
        CreativeModeTabUtil.accept(output, CoreBlocks.RUBBER_BLOCK);
        CreativeModeTabUtil.accept(output, HumanBlocks.DESK_TERMINAL_BLOCK);
        CreativeModeTabUtil.accept(output, HumanBlocks.RESONATOR_BLOCK);
        // Nov 29 - the human head (the default face; real ones drop from humans with their own look).
        output.accept(com.human.common.registry.init.HumanHeads.HUMAN_HEAD_ITEM.get());

        // [stated] Oct 31 - cosmetic furniture, Industrial editions (W-Y and USCM editions are in their faction tabs).
        com.human.common.registry.init.HumanCosmetics.decorItems(com.human.common.gameplay.cosmetic.CosmeticStyle.INDUSTRIAL)
            .forEach(item -> CreativeModeTabUtil.accept(output, item));
    };
}
