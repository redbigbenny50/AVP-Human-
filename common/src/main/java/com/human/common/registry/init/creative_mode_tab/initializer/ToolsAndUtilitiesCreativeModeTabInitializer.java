package com.human.common.registry.init.creative_mode_tab.initializer;

import com.human.common.gameplay.item.canister.UniversalCanisterItem;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.world.item.CreativeModeTab;

import java.util.function.Consumer;

public class ToolsAndUtilitiesCreativeModeTabInitializer {

    public static final Consumer<CreativeModeTab.Output> OUTPUT_CONSUMER = output -> {
        // The Building Better Worlds manuals lead the tab.
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanManuals.BUILDING_BETTER_WORLDS_1);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanManuals.BUILDING_BETTER_WORLDS_2);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanManuals.BUILDING_BETTER_WORLDS_3);
        // The Furnishing Better Worlds furniture catalogues.
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanManuals.FURNISHING_BETTER_WORLDS_1);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanManuals.FURNISHING_BETTER_WORLDS_2);
        // The genetics manual.
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanManuals.BUILDING_BETTER_LIFE_1);
        // The Cryotech's book.
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanManuals.THE_COLD_SHOULDER);
        // The Geology Table and the geode it cracks.
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeologist.TABLE_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeologist.GEODE);
        // The Cryo Station.
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanCryotech.STATION_ITEM);
        CreativeModeTabUtil.accept(output, HumanItems.DOG_TAG);
        CreativeModeTabUtil.accept(output, HumanItems.WY_MUSIC_DISC_1);
        CreativeModeTabUtil.accept(output, HumanItems.WY_MUSIC_DISC_1_FRAGMENT);
        CreativeModeTabUtil.accept(output, HumanItems.ARMOR_CASE);
        CreativeModeTabUtil.accept(output, HumanItems.GENE_READER);
        CreativeModeTabUtil.accept(output, HumanItems.SYRINGE);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneTubes.EMPTY_GENE_TUBE);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneticist.GENETICIST_STATION_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneticist.CLEANSER);
        // The Machinist's Workbench.
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanMachinist.WORKBENCH_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneStorage.GENE_STORAGE_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneStorage.WY_GENE_STORAGE_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneStorage.USCM_GENE_STORAGE_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneAnalyzer.GENE_ANALYZER_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneAnalyzer.WY_GENE_ANALYZER_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneAnalyzer.USCM_GENE_ANALYZER_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneSeparator.GENE_SEPARATOR_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneSeparator.WY_GENE_SEPARATOR_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneSeparator.USCM_GENE_SEPARATOR_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneRecombinator.GENE_RECOMBINATOR_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneRecombinator.WY_GENE_RECOMBINATOR_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneRecombinator.USCM_GENE_RECOMBINATOR_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneSplicer.GENE_SPLICER_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneSplicer.WY_GENE_SPLICER_ITEM);
        CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanGeneSplicer.USCM_GENE_SPLICER_ITEM);
        CreativeModeTabUtil.accept(output, HumanItems.CANISTER);

        // One full canister for every fluid that fits one, any mod's included, read from the fluid registry when the
        // tab is
        // built. The legacy water, lava and latex canisters are left out on purpose.
        for (var fluid : UniversalCanisterItem.canisterFluids()) {
            CreativeModeTabUtil.accept(output, UniversalCanisterItem.filled(fluid, UniversalCanisterItem.CAPACITY));
        }

        CreativeModeTabUtil.accept(output, HumanItems.HONEY_BUCKET);
        CreativeModeTabUtil.accept(output, HumanItems.CRYOFLUID_BUCKET);

        // The xeno acids come from avp_alien's chitin; without avp_alien they are hidden.
        if (com.human.common.gameplay.acid.AcidAvailability.available()) {
            CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanChemicals.XENO_ACID_BUCKET);
            CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanChemicals.NETHER_XENO_ACID_BUCKET);
            CreativeModeTabUtil.accept(output, com.human.common.registry.init.HumanChemicals.IRRADIATED_XENO_ACID_BUCKET);
        }
        CreativeModeTabUtil.accept(output, HumanItems.TITANIUM_CAPTURE_CORD);
        CreativeModeTabUtil.accept(output, HumanItems.MILK_CANISTER);
        CreativeModeTabUtil.accept(output, HumanItems.POWDER_SNOW_CANISTER);
        CreativeModeTabUtil.accept(output, HumanItems.STEEL_AXE);
        CreativeModeTabUtil.accept(output, HumanItems.STEEL_HOE);
        CreativeModeTabUtil.accept(output, HumanItems.STEEL_PICKAXE);
        CreativeModeTabUtil.accept(output, HumanItems.STEEL_SHOVEL);
        CreativeModeTabUtil.accept(output, HumanItems.STEEL_SWORD);
        CreativeModeTabUtil.accept(output, HumanItems.TACTICAL_KNIFE);
        CreativeModeTabUtil.accept(output, HumanItems.TITANIUM_AXE);
        CreativeModeTabUtil.accept(output, HumanItems.TITANIUM_HOE);
        CreativeModeTabUtil.accept(output, HumanItems.TITANIUM_PICKAXE);
        CreativeModeTabUtil.accept(output, HumanItems.TITANIUM_SHOVEL);
        CreativeModeTabUtil.accept(output, HumanItems.TITANIUM_SWORD);
    };
}
