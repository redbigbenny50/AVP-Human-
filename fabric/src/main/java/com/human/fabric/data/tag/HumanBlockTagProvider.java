package com.human.fabric.data.tag;

import com.blib.api.common.tag.v1.CommonBlockTags;
import com.human.Human;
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
import com.human.common.registry.tag.HumanBlockTags;
import com.human.compatibility.HumanCommonBlockTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;

import java.util.Collection;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;
import java.util.stream.Stream;

public class HumanBlockTagProvider extends FabricTagProvider.BlockTagProvider {

    public HumanBlockTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        addConcreteBlocks();
        addFerroaluminumBlocks();
        addIndustrialConcreteBlocks();
        addIndustrialGlassFullBlocks();
        addIndustrialGlassPaneBlocks();
        addIndustrialGlassBlocks();
        addPaddingBlocks();
        addPlasticBlocks();
        addSteelBlocks();
        addCompositeBlocks();
        addTitaniumBlocks();
        addClimbableBlocks();
        addSignBlocks();
        addMineableWithAxeBlocks();
        addMineableWithHoeBlocks();
        addMineableWithPickaxeBlocks();
        addMineableWithShovelBlocks();
        addNeedsStoneToolBlocks();
        addNeedsIronToolBlocks();
        addMarineSpawnBlocks();
        addRazorWireBlocks();
        addRadioactiveBlocks();

        addAutomatedBlockTags();
        addCommonBlockTags();
        addCompatibilityBlockTags();
        addCarryOnBlacklist();
    }

    /**
     * [stated] Nov 14 - "any of our multiblocks should not be able to get picked up" by Carry On. Carry On reads its
     * own {@code carryon:block_blacklist} tag (the block twin of the {@code carryon:entity_blacklist} avp_alien fills),
     * so this is plain data: nothing here depends on Carry On, and without it the tag is never read.
     * <p>
     * Picking up one block of these leaves the rest broken: a joined cryotank, fluid tank or aquarium loses its
     * formation (a frozen specimen would thaw), and a machine spread over several spaces loses its core. Found by TYPE
     * over every registered block, so new editions are covered by the next datagen with no list to keep up:
     * </p>
     * <ul>
     * <li>joining tanks - cryotank, fluid tank (every material), aquarium;</li>
     * <li>the cryotube controller, which runs its tanks over conduit;</li>
     * <li>machines over several spaces - fabricator, quarry terminal and its frame and containment, the gene machines
     * (anything marked as a machine part), and every cosmetic piece or crafter covering more than one cell.</li>
     * </ul>
     * ⚠ NOT {@code c:relocation_not_supported}: ship mods (Sable / Create) read that too, and these blocks are meant to
     * travel on ships - fuse panels already follow their ship.
     */
    private void addCarryOnBlacklist() {
        var builder = getOrCreateTagBuilder(foreignBlockTag("carryon", "block_blacklist"));
        BuiltInRegistries.BLOCK.entrySet()
            .stream()
            .filter(entry -> entry.getKey().location().getNamespace().equals(Human.MOD_ID))
            .map(java.util.Map.Entry::getValue)
            .filter(HumanBlockTagProvider::isMultiblock)
            .sorted(java.util.Comparator.comparing(block -> BuiltInRegistries.BLOCK.getKey(block).toString()))
            .forEach(builder::add);
    }

    private static boolean isMultiblock(Block block) {
        if (block instanceof com.human.common.gameplay.cosmetic.CosmeticMultiblock multiblock) {
            return multiblock.cells().length > 1;
        }
        return block instanceof com.human.common.gameplay.block.cryo.CryotankBlock
            || block instanceof com.human.common.gameplay.block.cryo.CryotubeControllerBlock
            || block instanceof com.human.common.gameplay.block.tank.FluidTankBlock
            || block instanceof com.human.common.gameplay.aquarium.AquariumTankBlock
            || block instanceof com.human.common.gameplay.fabrication.FabricatorBlock
            || block instanceof com.human.common.gameplay.quarry.QuarryTerminalBlock
            || block instanceof com.human.common.gameplay.quarry.QuarryFrameBlock
            || block instanceof com.human.common.gameplay.quarry.QuarryContainmentBlock
            || block instanceof com.human.common.gameplay.power.PowerParts.PartBlock;
    }

    private void addRazorWireBlocks() {
        getOrCreateTagBuilder(HumanBlockTags.RAZOR_WIRE).add(HumanBlocks.RAZOR_WIRE.get());
        // [stated] Sep 30: what a fuse panel powers as-is. Machines need a hub chip instead; lights, doors and access
        // panels join this tag when they exist.
        getOrCreateTagBuilder(HumanBlockTags.FUSE_DEVICES).add(HumanBlocks.DESK_TERMINAL_BLOCK.get(), HumanBlocks.RESONATOR_BLOCK.get());
    }

    /**
     * Placed radiation sources: blocks that irradiate anything standing NEAR them, not merely walked on. Other mods
     * contribute to these tags as well - avp_alien injects the irradiated hive materials, which is what makes an
     * irradiated hive somewhere you cannot linger without a suit.
     */
    private void addRadioactiveBlocks() {
        getOrCreateTagBuilder(HumanBlockTags.RADIOACTIVE_BLOCKS)
            .add(CoreBlocks.AUTUNITE_ORE.get());

        getOrCreateTagBuilder(HumanBlockTags.HIGHLY_RADIOACTIVE_BLOCKS)
            .add(
                CoreBlocks.AUTUNITE_BLOCK.get(),
                CoreBlocks.URANIUM_BLOCK.get(),
                CoreBlocks.TRINITITE_BLOCK.get()
            );
    }

    private void addMarineSpawnBlocks() {
        getOrCreateTagBuilder(HumanBlockTags.MARINE_SPAWN_BLOCKS).add(
            HumanPaddingBlocks.DYE_COLOR_TO_PANEL_PADDING.get(DyeColor.BLACK).get(),
            HumanPlasticBlocks.DYE_COLOR_TO_CUT_PLASTIC_SLAB.get(DyeColor.LIGHT_GRAY).get(),
            HumanPlasticBlocks.DYE_COLOR_TO_CUT_PLASTIC_SLAB.get(DyeColor.GRAY).get(),
            HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE.get(DyeColor.BLACK).get(),
            Blocks.CYAN_TERRACOTTA,
            Blocks.MOSS_BLOCK,
            HumanFerroaluminumBlocks.FERROALUMINUM_TREAD.get(),
            HumanSteelBlocks.STEEL_TREAD.get(),
            Blocks.GRAVEL,
            HumanSteelBlocks.STEEL_GRATE.get(),
            HumanTitaniumBlocks.TITANIUM_TREAD.get()
        );
    }

    private void addAutomatedBlockTags() {
        var buttonTagProvider = getOrCreateTagBuilder(BlockTags.BUTTONS);
        var doorTagProvider = getOrCreateTagBuilder(BlockTags.DOORS);
        var fenceTagProvider = getOrCreateTagBuilder(BlockTags.FENCES);
        var pressurePlateTagProvider = getOrCreateTagBuilder(BlockTags.PRESSURE_PLATES);
        var slabTagProvider = getOrCreateTagBuilder(BlockTags.SLABS);
        var stairsTagProvider = getOrCreateTagBuilder(BlockTags.STAIRS);
        var trapdoorTagProvider = getOrCreateTagBuilder(BlockTags.TRAPDOORS);
        var wallTagBuilder = getOrCreateTagBuilder(BlockTags.WALLS);

        // Soundproof glass. Wool sits in both of these and they do DIFFERENT jobs: OCCLUDES_VIBRATION_SIGNALS stops a
        // vibration escaping a space enclosed by the block, DAMPENS_VIBRATIONS stops the block itself emitting one when
        // walked on or broken. Wool has both, so glass needs both to behave the way people expect wool to.
        //
        // Added as the whole family tag rather than block by block, so anything added to industrial glass later is
        // soundproof for free.
        getOrCreateTagBuilder(BlockTags.OCCLUDES_VIBRATION_SIGNALS).addTag(HumanBlockTags.INDUSTRIAL_GLASS);
        getOrCreateTagBuilder(BlockTags.DAMPENS_VIBRATIONS).addTag(HumanBlockTags.INDUSTRIAL_GLASS);

        Human.MOD.registries().getAllHolders(BuiltInRegistries.BLOCK).forEach(deferredHolder -> {
            var block = deferredHolder.get();

            if (block instanceof ButtonBlock) {
                buttonTagProvider.add(block);
            }

            if (block instanceof DoorBlock) {
                doorTagProvider.add(block);
            }

            if (block instanceof FenceBlock) {
                fenceTagProvider.add(block);
            }

            if (block instanceof PressurePlateBlock) {
                pressurePlateTagProvider.add(block);
            }

            if (block instanceof SlabBlock) {
                slabTagProvider.add(block);
            }

            if (block instanceof StairBlock) {
                stairsTagProvider.add(block);
            }

            if (block instanceof TrapDoorBlock) {
                trapdoorTagProvider.add(block);
            }

            if (block instanceof WallBlock) {
                wallTagBuilder.add(block);
            }
        });
    }

    private void addNeedsIronToolBlocks() {
        getOrCreateTagBuilder(BlockTags.NEEDS_IRON_TOOL)
            .addTag(HumanBlockTags.INDUSTRIAL_CONCRETE)
            .addTag(HumanBlockTags.INDUSTRIAL_GLASS)
            .addTag(HumanBlockTags.COMPOSITE)
            .addTag(HumanBlockTags.STEEL)
            .addTag(HumanBlockTags.TITANIUM)
            .add(
                HumanBlocks.AMMO_CHEST.get(),
                HumanBlocks.BATTERY.get(),
                HumanBlocks.CHARGING_HUB.get(),
                HumanBlocks.MACHINE_BLOCK.get(),
                HumanBlocks.ELECTRIC_FURNACE.get(),
                HumanBlocks.ELECTRIC_SMOKER.get(),
                HumanBlocks.ELECTRIC_BLAST_FURNACE.get(),
                HumanBlocks.ELECTRIC_INDUSTRIAL_FURNACE.get(),
                HumanBlocks.ELECTRIC_GRINDER.get(),
                HumanBlocks.FUSE_PANEL.get(),
                HumanBlocks.ELECTRIC_PRESS.get(),
                HumanBlocks.ELECTRIC_HYDRATOR.get(),
                HumanBlocks.ELECTRIC_FREEZER.get(),
                // [stated] Oct 17 - the distributor, the same family as the freezer.
                com.human.common.registry.init.HumanDistributor.DISTRIBUTOR.get(),
                com.human.common.registry.init.HumanDistributor.WY_DISTRIBUTOR.get(),
                com.human.common.registry.init.HumanDistributor.USCM_DISTRIBUTOR.get(),
                // [stated] Nov 12 - the Uranium Processor, the same family.
                com.human.common.registry.init.HumanUraniumProcessor.URANIUM_PROCESSOR.get(),
                com.human.common.registry.init.HumanUraniumProcessor.WY_URANIUM_PROCESSOR.get(),
                com.human.common.registry.init.HumanUraniumProcessor.USCM_URANIUM_PROCESSOR.get(),
                HumanBlocks.ELECTRONICS_WORKSTATION.get(),
                // [stated] Nov 16 - the Machinist's Workbench, like the workstation.
                com.human.common.registry.init.HumanMachinist.WORKBENCH.get(),
                // [stated] Nov 17 - the Geology Table, the same steel cabinet.
                com.human.common.registry.init.HumanGeologist.TABLE.get(),
                // [stated] Dec 2 - the Cryo Station, the same steel cabinet.
                com.human.common.registry.init.HumanCryotech.STATION.get(),
                // Faster with a pickaxe; deliberately NOT in needs_*_tool - see CanisterBlock.
                CoreBlocks.DEEPSLATE_TITANIUM_ORE.get(),
                HumanBlocks.DESK_TERMINAL_BLOCK.get(),
                HumanBlocks.INDUSTRIAL_FURNACE.get(),
                HumanBlocks.INFINITE_POWER_GENERATOR.get(),
                com.human.common.registry.init.HumanCreativeBlocks.CREATIVE_BATTERY.get(),
                com.human.common.registry.init.HumanCreativeBlocks.CREATIVE_FLUID_TANK.get(),
                HumanBlocks.LEAD_CHEST.get(),
                HumanBlocks.NUKE_BLOCK.get(),
                CoreBlocks.RAW_TITANIUM_BLOCK.get(),
                HumanBlocks.REDSTONE_GENERATOR.get(),
                HumanBlocks.RESONATOR_BLOCK.get(),
                HumanBlocks.SENTRY_TURRET.get(),
                HumanBlocks.HYDROELECTRIC_GENERATOR.get(),
                HumanBlocks.SOLAR_PANEL.get(),
                HumanBlocks.THERMOELECTRIC_GENERATOR.get(),
                HumanBlocks.AEROKINETIC_GENERATOR.get(),
                CoreBlocks.TRINITITE_BLOCK.get(),
                CoreBlocks.URANIUM_BLOCK.get()
            );
    }

    private void addNeedsStoneToolBlocks() {
        getOrCreateTagBuilder(BlockTags.NEEDS_STONE_TOOL)
            .addTag(HumanBlockTags.FERROALUMINUM)
            .addTag(HumanBlockTags.PADDING)
            .addTag(HumanBlockTags.PLASTIC)
            .add(
                CoreBlocks.BAUXITE_ORE.get(),
                HumanBlocks.BLUEPRINT_BLOCK.get(),
                HumanBlocks.CABLE.get(),
                CoreBlocks.GALENA_ORE.get(),
                CoreBlocks.RAW_BAUXITE_BLOCK.get()
            );
    }

    private void addMineableWithShovelBlocks() {
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_SHOVEL)
            .add(
                CoreBlocks.ASH_BLOCK.get(),
                CoreBlocks.SILICA_GRAVEL.get()
            );
    }

    private void addMineableWithPickaxeBlocks() {
        // Oct 13 quality check: drive bays and every storage crate mine at pickaxe speed. Neither needs a tool to drop
        // -
        // this only stops a pickaxe being as slow as a bare hand on them.
        // Oct 24 - the Create converters: OPTIONAL entries - the blocks exist only on NeoForge with Create installed,
        // and
        // a required entry for a missing block would fail the whole tag.
        var pickaxe = getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE);
        pickaxe.addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "steel_alternator"));
        pickaxe.addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "steel_electric_gearbox"));
        pickaxe.addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "wy_alternator"));
        pickaxe.addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "wy_electric_gearbox"));
        pickaxe.addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "uscm_alternator"));
        pickaxe.addOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "uscm_electric_gearbox"));

        var storagePickaxe = getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE);

        storagePickaxe.add(com.human.common.registry.init.HumanFabrication.DRIVE_BAY.get());
        storagePickaxe.add(com.human.common.registry.init.HumanFabrication.WY_DRIVE_BAY.get());
        storagePickaxe.add(com.human.common.registry.init.HumanFabrication.USCM_DRIVE_BAY.get());
        storagePickaxe.add(com.human.common.registry.init.HumanFabrication.FABRICATOR.get());
        storagePickaxe.add(com.human.common.registry.init.HumanFabrication.WY_FABRICATOR.get());
        storagePickaxe.add(com.human.common.registry.init.HumanFabrication.USCM_FABRICATOR.get());
        // [stated] Oct 17 - the vaporizer, both of its blocks (breaking the top breaks the machine).
        storagePickaxe.add(com.human.common.registry.init.HumanVaporizer.VAPORIZER.get());
        storagePickaxe.add(com.human.common.registry.init.HumanVaporizer.WY_VAPORIZER.get());
        storagePickaxe.add(com.human.common.registry.init.HumanVaporizer.USCM_VAPORIZER.get());
        storagePickaxe.add(com.human.common.registry.init.HumanVaporizer.VAPORIZER_TOP.get());
        // The quarry terminals and frame mine at pickaxe speed; like the fabricator, no tool is needed to drop them.
        storagePickaxe.add(com.human.common.registry.init.HumanQuarry.QUARRY_TERMINAL.get());
        storagePickaxe.add(com.human.common.registry.init.HumanQuarry.WY_QUARRY_TERMINAL.get());
        storagePickaxe.add(com.human.common.registry.init.HumanQuarry.USCM_QUARRY_TERMINAL.get());
        storagePickaxe.add(com.human.common.registry.init.HumanQuarry.QUARRY_FRAME.get());
        com.human.common.registry.init.HumanCrates.BLOCK_BY_TYPE.values().forEach(crate -> storagePickaxe.add(crate.get()));
        // [stated] Sep 28 - the USCM base set mines with a pickaxe.
        com.human.common.registry.init.block.HumanUscmBlocks.ALL.forEach(block -> storagePickaxe.add(block.get()));
        // [stated] Oct 20 - the W-Y building set mines with a pickaxe.
        com.human.common.registry.init.block.HumanWyBlocks.ALL.forEach(block -> storagePickaxe.add(block.get()));
        // [stated] Oct 30 - the W-Y and USCM slabs, stairs and walls: pickaxe, and the vanilla shape tags (a wall only
        // connects to blocks in #minecraft:walls).
        java.util.stream.Stream.concat(
            com.human.common.registry.init.block.HumanWyBlocks.SHAPES.stream(),
            com.human.common.registry.init.block.HumanUscmBlocks.SHAPES.stream()
        ).forEach(shape -> {
            storagePickaxe.add(shape.block().get());
            getOrCreateTagBuilder(switch (shape.kind()) {
                case SLAB -> BlockTags.SLABS;
                case STAIRS -> BlockTags.STAIRS;
                case WALL -> BlockTags.WALLS;
            }).add(shape.block().get());
        });

        // Nov 2 - the aquarium tank.
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE).add(com.human.common.registry.init.HumanAquarium.AQUARIUM_TANK.get());

        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE)
            .addTag(HumanBlockTags.CONCRETE)
            .addTag(HumanBlockTags.FERROALUMINUM)
            .addTag(HumanBlockTags.INDUSTRIAL_CONCRETE)
            .addTag(HumanBlockTags.INDUSTRIAL_GLASS)
            .addTag(HumanBlockTags.PADDING)
            .addTag(HumanBlockTags.PLASTIC)
            .addTag(HumanBlockTags.COMPOSITE)
            .addTag(HumanBlockTags.STEEL)
            .addTag(HumanBlockTags.TITANIUM)
            .add(

                CoreBlocks.ALUMINUM_BLOCK.get(),
                HumanBlocks.AMMO_CHEST.get(),
                CoreBlocks.AUTUNITE_BLOCK.get(),
                CoreBlocks.AUTUNITE_ORE.get(),
                CoreBlocks.BAUXITE_ORE.get(),
                CoreBlocks.BRASS_BLOCK.get(),
                CoreBlocks.DEEPSLATE_TITANIUM_ORE.get(),
                CoreBlocks.DEEPSLATE_ZINC_ORE.get(),
                HumanBlocks.DESK_TERMINAL_BLOCK.get(),
                CoreBlocks.GALENA_ORE.get(),
                HumanBlocks.INDUSTRIAL_FURNACE.get(),
                HumanBlocks.INFINITE_POWER_GENERATOR.get(),

                CoreBlocks.LEAD_BLOCK.get(),
                HumanBlocks.LEAD_CHEST.get(),
                CoreBlocks.LITHIUM_BLOCK.get(),
                CoreBlocks.LITHIUM_ORE.get(),
                CoreBlocks.MONAZITE_ORE.get(),

                HumanBlocks.BATTERY.get(),
                HumanBlocks.CHARGING_HUB.get(),
                HumanBlocks.MACHINE_BLOCK.get(),
                HumanBlocks.ELECTRIC_FURNACE.get(),
                HumanBlocks.ELECTRIC_SMOKER.get(),
                HumanBlocks.ELECTRIC_BLAST_FURNACE.get(),
                HumanBlocks.ELECTRIC_INDUSTRIAL_FURNACE.get(),
                HumanBlocks.ELECTRIC_GRINDER.get(),
                HumanBlocks.FUSE_PANEL.get(),
                HumanBlocks.FLUID_PIPE.get(),
                HumanBlocks.ITEM_PIPE.get(),
                HumanBlocks.CANISTER_BLOCK.get(),
                HumanBlocks.STEEL_FLUID_TANK.get(),
                HumanBlocks.FERROALUMINUM_FLUID_TANK.get(),
                HumanBlocks.ALUMINUM_FLUID_TANK.get(),
                HumanBlocks.TITANIUM_FLUID_TANK.get(),
                HumanBlocks.WY_FLUID_TANK.get(),
                HumanBlocks.USCM_FLUID_TANK.get(),
                HumanBlocks.ELECTRIC_PRESS.get(),
                HumanBlocks.ELECTRIC_HYDRATOR.get(),
                HumanBlocks.ELECTRIC_FREEZER.get(),
                // [stated] Oct 17 - the distributor, the same family as the freezer.
                com.human.common.registry.init.HumanDistributor.DISTRIBUTOR.get(),
                com.human.common.registry.init.HumanDistributor.WY_DISTRIBUTOR.get(),
                com.human.common.registry.init.HumanDistributor.USCM_DISTRIBUTOR.get(),
                // [stated] Nov 12 - the Uranium Processor, the same family.
                com.human.common.registry.init.HumanUraniumProcessor.URANIUM_PROCESSOR.get(),
                com.human.common.registry.init.HumanUraniumProcessor.WY_URANIUM_PROCESSOR.get(),
                com.human.common.registry.init.HumanUraniumProcessor.USCM_URANIUM_PROCESSOR.get(),
                HumanBlocks.ELECTRONICS_WORKSTATION.get(),
                // [stated] Nov 16 - the Machinist's Workbench, like the workstation.
                com.human.common.registry.init.HumanMachinist.WORKBENCH.get(),
                // [stated] Nov 17 - the Geology Table, the same steel cabinet.
                com.human.common.registry.init.HumanGeologist.TABLE.get(),
                // [stated] Dec 2 - the Cryo Station, the same steel cabinet.
                com.human.common.registry.init.HumanCryotech.STATION.get(),
                HumanBlocks.HYDROELECTRIC_GENERATOR.get(),
                HumanBlocks.SOLAR_PANEL.get(),
                HumanBlocks.THERMOELECTRIC_GENERATOR.get(),
                HumanBlocks.AEROKINETIC_GENERATOR.get(),

                HumanBlocks.NUKE_BLOCK.get(),
                CoreBlocks.RAW_BAUXITE_BLOCK.get(),
                CoreBlocks.RAW_GALENA_BLOCK.get(),
                CoreBlocks.RAW_MONAZITE_BLOCK.get(),
                CoreBlocks.RAW_ZINC_BLOCK.get(),
                HumanBlocks.REDSTONE_GENERATOR.get(),

                HumanBlocks.RESONATOR_BLOCK.get(),
                HumanBlocks.SENTRY_TURRET.get(),
                CoreBlocks.SILICON_BLOCK.get(),
                CoreBlocks.TRINITITE_BLOCK.get(),
                CoreBlocks.URANIUM_BLOCK.get(),
                CoreBlocks.ZINC_BLOCK.get(),
                CoreBlocks.ZINC_ORE.get(),
                HumanBlocks.CRYOCONDUIT.get(),
                HumanBlocks.CRYOTANK.get(),
                HumanBlocks.CRYOTUBE_CONTROLLER.get(),
                HumanBlocks.STEEL_CRYOTUBE_CONTROLLER.get(),
                HumanBlocks.WY_CRYOTUBE_CONTROLLER.get(),
                HumanBlocks.USCM_CRYOTUBE_CONTROLLER.get()
            );
    }

    private void addMineableWithAxeBlocks() {
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_AXE)
            .add(
                HumanBlocks.BLUEPRINT_BLOCK.get(),
                HumanBlocks.CABLE.get()
            );
    }

    /** Oct 1: the kelp block breaks like the hay bale it copies. */
    private void addMineableWithHoeBlocks() {
        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_HOE)
            .add(CoreBlocks.KELP_BLOCK.get());
    }

    /**
     * [stated] Oct 23 - the metal signs join vanilla's four sign tags (which roll up into all_signs and
     * all_hanging_signs, read by vanilla's own sign handling and by other mods) and are mined with a pickaxe.
     */
    private void addSignBlocks() {
        var standing = getOrCreateTagBuilder(BlockTags.STANDING_SIGNS);
        var wall = getOrCreateTagBuilder(BlockTags.WALL_SIGNS);
        var ceiling = getOrCreateTagBuilder(BlockTags.CEILING_HANGING_SIGNS);
        var wallHanging = getOrCreateTagBuilder(BlockTags.WALL_HANGING_SIGNS);
        var pickaxe = getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE);

        for (var set : com.human.common.registry.init.HumanSigns.all()) {
            standing.add(set.sign().get());
            wall.add(set.wallSign().get());
            ceiling.add(set.hangingSign().get());
            wallHanging.add(set.wallHangingSign().get());
            set.blocks().forEach(block -> pickaxe.add(block.get()));
        }
    }

    private void addClimbableBlocks() {
        // Oct 21 - the metal ladders climb like any ladder. They are also mined with a pickaxe, like the rest of the
        // metal bars and chains; chains also join the shared chain tag other mods read.
        getOrCreateTagBuilder(BlockTags.CLIMBABLE)
            .add(
                com.human.common.registry.init.HumanMetalFixtures.STEEL_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.TITANIUM_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_LADDER.get()
            );

        getOrCreateTagBuilder(BlockTags.MINEABLE_WITH_PICKAXE)
            .add(
                com.human.common.registry.init.HumanMetalFixtures.STEEL_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.TITANIUM_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.STEEL_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.TITANIUM_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_LADDER.get(),
                com.human.common.registry.init.HumanMetalFixtures.TITANIUM_BARS.get(),
                com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_BARS.get(),
                com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_BARS.get(),
                com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_BARS.get()
            );

        getOrCreateTagBuilder(
            net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.BLOCK,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "chains")
            )
        )
            .setReplace(false)
            .add(
                com.human.common.registry.init.HumanMetalFixtures.STEEL_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.TITANIUM_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.FERROALUMINUM_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.ALUMINUM_CHAIN.get(),
                com.human.common.registry.init.HumanMetalFixtures.COMPOSITE_CHAIN.get()
            );

        getOrCreateTagBuilder(BlockTags.CLIMBABLE)
            .add(
                HumanFerroaluminumBlocks.FERROALUMINUM_CHAIN_FENCE.get(),
                HumanSteelBlocks.STEEL_CHAIN_FENCE.get(),
                HumanCompositeBlocks.COMPOSITE_CHAIN_FENCE.get(),
                HumanTitaniumBlocks.TITANIUM_CHAIN_FENCE.get()
            );
    }

    private void addTitaniumBlocks() {
        getOrCreateTagBuilder(HumanBlockTags.TITANIUM)
            .add(
                HumanTitaniumBlocks.CHISELED_TITANIUM.get(),
                HumanTitaniumBlocks.CUT_TITANIUM.get(),
                HumanTitaniumBlocks.CUT_TITANIUM_SLAB.get(),
                HumanTitaniumBlocks.CUT_TITANIUM_STAIRS.get(),
                CoreBlocks.DEEPSLATE_TITANIUM_ORE.get(),
                CoreBlocks.RAW_TITANIUM_BLOCK.get(),
                HumanTitaniumBlocks.TITANIUM_BLOCK.get(),
                HumanTitaniumBlocks.TITANIUM_BUTTON.get(),
                HumanTitaniumBlocks.TITANIUM_CHAIN_FENCE.get(),
                HumanTitaniumBlocks.TITANIUM_COLUMN.get(),
                HumanTitaniumBlocks.TITANIUM_DOOR.get(),
                HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING.get(),
                HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_FASTENED_SIDING_STAIRS.get(),
                HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING.get(),
                HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_FASTENED_STANDING_STAIRS.get(),
                HumanTitaniumBlocks.TITANIUM_GRATE.get(),
                HumanTitaniumBlocks.TITANIUM_GRATE_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_GRATE_STAIRS.get(),
                HumanTitaniumBlocks.TITANIUM_PLATING.get(),
                HumanTitaniumBlocks.TITANIUM_PLATING_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_PLATING_STAIRS.get(),
                HumanTitaniumBlocks.TITANIUM_PRESSURE_PLATE.get(),
                HumanTitaniumBlocks.TITANIUM_SIDING.get(),
                HumanTitaniumBlocks.TITANIUM_SIDING_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_SIDING_STAIRS.get(),
                HumanTitaniumBlocks.TITANIUM_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_STAIRS.get(),
                HumanTitaniumBlocks.TITANIUM_STANDING.get(),
                HumanTitaniumBlocks.TITANIUM_STANDING_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_STANDING_STAIRS.get(),
                HumanTitaniumBlocks.TITANIUM_TRAP_DOOR.get(),
                HumanTitaniumBlocks.TITANIUM_TREAD.get(),
                HumanTitaniumBlocks.TITANIUM_TREAD_SLAB.get(),
                HumanTitaniumBlocks.TITANIUM_TREAD_STAIRS.get()
            );
    }

    private void addSteelBlocks() {
        getOrCreateTagBuilder(HumanBlockTags.STEEL)
            .add(
                HumanSteelBlocks.CHISELED_STEEL.get(),
                HumanSteelBlocks.CUT_STEEL.get(),
                HumanSteelBlocks.CUT_STEEL_SLAB.get(),
                HumanSteelBlocks.CUT_STEEL_STAIRS.get(),
                HumanSteelBlocks.STEEL_BARS.get(),
                HumanSteelBlocks.STEEL_BLOCK.get(),
                HumanSteelBlocks.STEEL_BUTTON.get(),
                HumanSteelBlocks.STEEL_CHAIN_FENCE.get(),
                HumanSteelBlocks.STEEL_COLUMN.get(),
                HumanSteelBlocks.STEEL_DOOR.get(),
                HumanSteelBlocks.STEEL_FASTENED_SIDING.get(),
                HumanSteelBlocks.STEEL_FASTENED_SIDING_SLAB.get(),
                HumanSteelBlocks.STEEL_FASTENED_SIDING_STAIRS.get(),
                HumanSteelBlocks.STEEL_FASTENED_STANDING.get(),
                HumanSteelBlocks.STEEL_FASTENED_STANDING_SLAB.get(),
                HumanSteelBlocks.STEEL_FASTENED_STANDING_STAIRS.get(),
                HumanSteelBlocks.STEEL_GRATE.get(),
                HumanSteelBlocks.STEEL_GRATE_SLAB.get(),
                HumanSteelBlocks.STEEL_GRATE_STAIRS.get(),
                HumanSteelBlocks.STEEL_PLATING.get(),
                HumanSteelBlocks.STEEL_PLATING_SLAB.get(),
                HumanSteelBlocks.STEEL_PLATING_STAIRS.get(),
                HumanSteelBlocks.STEEL_PRESSURE_PLATE.get(),
                HumanSteelBlocks.STEEL_SIDING.get(),
                HumanSteelBlocks.STEEL_SIDING_SLAB.get(),
                HumanSteelBlocks.STEEL_SIDING_STAIRS.get(),
                HumanSteelBlocks.STEEL_SLAB.get(),
                HumanSteelBlocks.STEEL_STAIRS.get(),
                HumanSteelBlocks.STEEL_STANDING.get(),
                HumanSteelBlocks.STEEL_STANDING_SLAB.get(),
                HumanSteelBlocks.STEEL_STANDING_STAIRS.get(),
                HumanSteelBlocks.STEEL_TRAP_DOOR.get(),
                HumanSteelBlocks.STEEL_TREAD.get(),
                HumanSteelBlocks.STEEL_TREAD_SLAB.get(),
                HumanSteelBlocks.STEEL_TREAD_STAIRS.get()
            );
    }

    private void addCompositeBlocks() {
        getOrCreateTagBuilder(HumanBlockTags.COMPOSITE)
            .add(
                HumanCompositeBlocks.CHISELED_COMPOSITE.get(),
                HumanCompositeBlocks.CUT_COMPOSITE.get(),
                HumanCompositeBlocks.CUT_COMPOSITE_SLAB.get(),
                HumanCompositeBlocks.CUT_COMPOSITE_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_BLOCK.get(),
                HumanCompositeBlocks.COMPOSITE_BUTTON.get(),
                HumanCompositeBlocks.COMPOSITE_CHAIN_FENCE.get(),
                HumanCompositeBlocks.COMPOSITE_COLUMN.get(),
                HumanCompositeBlocks.COMPOSITE_DOOR.get(),
                HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING.get(),
                HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_FASTENED_SIDING_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING.get(),
                HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_FASTENED_STANDING_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_GRATE.get(),
                HumanCompositeBlocks.COMPOSITE_GRATE_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_GRATE_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_PLATING.get(),
                HumanCompositeBlocks.COMPOSITE_PLATING_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_PLATING_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_PRESSURE_PLATE.get(),
                HumanCompositeBlocks.COMPOSITE_SIDING.get(),
                HumanCompositeBlocks.COMPOSITE_SIDING_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_SIDING_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_STANDING.get(),
                HumanCompositeBlocks.COMPOSITE_STANDING_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_STANDING_STAIRS.get(),
                HumanCompositeBlocks.COMPOSITE_TRAP_DOOR.get(),
                HumanCompositeBlocks.COMPOSITE_TREAD.get(),
                HumanCompositeBlocks.COMPOSITE_TREAD_SLAB.get(),
                HumanCompositeBlocks.COMPOSITE_TREAD_STAIRS.get()
            );
    }

    private void addPlasticBlocks() {
        var plasticTagBuilder = getOrCreateTagBuilder(HumanBlockTags.PLASTIC);

        TagProviderUtil.getPlasticBlockStream()
            .forEach(plasticTagBuilder::add);

        // Nov 4 - facades are plastic: acid-proof and xeno-proof (avp_alien acid_immune / xenomorph_immune include this
        // tag), Gigeresque acid-resistant, and mined like plastic (pickaxe, stone tier).
        com.human.common.registry.init.HumanFacades.blockList().forEach(block -> plasticTagBuilder.add(block.get()));
    }

    private void addPaddingBlocks() {
        var paddingTagBuilder = getOrCreateTagBuilder(HumanBlockTags.PADDING);

        Stream.of(
            HumanPaddingBlocks.DYE_COLOR_TO_PADDING,
            HumanPaddingBlocks.DYE_COLOR_TO_PADDING_SLAB,
            HumanPaddingBlocks.DYE_COLOR_TO_PADDING_STAIRS,
            HumanPaddingBlocks.DYE_COLOR_TO_PANEL_PADDING,
            HumanPaddingBlocks.DYE_COLOR_TO_PANEL_PADDING_SLAB,
            HumanPaddingBlocks.DYE_COLOR_TO_PANEL_PADDING_STAIRS,
            HumanPaddingBlocks.DYE_COLOR_TO_PIPE_PADDING,
            HumanPaddingBlocks.DYE_COLOR_TO_PIPE_PADDING_SLAB,
            HumanPaddingBlocks.DYE_COLOR_TO_PIPE_PADDING_STAIRS,
            HumanPaddingBlocks.DYE_COLOR_TO_TILE_PADDING,
            HumanPaddingBlocks.DYE_COLOR_TO_TILE_PADDING_SLAB,
            HumanPaddingBlocks.DYE_COLOR_TO_TILE_PADDING_STAIRS
        )
            .map(Map::values)
            .flatMap(Collection::stream)
            .map(Supplier::get)
            .forEach(paddingTagBuilder::add);

        // Nov 4 - Panel Padding Murals are padding: same mining rules (pickaxe, stone tier).
        com.human.common.registry.init.block.HumanMuralBlocks.blocks().values().forEach(block -> paddingTagBuilder.add(block.get()));
    }

    private void addIndustrialGlassBlocks() {
        var industrialGlassTagBuilder = getOrCreateTagBuilder(HumanBlockTags.INDUSTRIAL_GLASS)
            .addTag(HumanBlockTags.INDUSTRIAL_GLASS_BLOCK)
            .addTag(HumanBlockTags.INDUSTRIAL_GLASS_PANE)
            .add(
                HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_DOOR.get(),
                HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_SLAB.get(),
                HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_STAIRS.get(),
                HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_TRAP_DOOR.get(),
                HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_WALL.get()
            );

        Stream.of(
            HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_STAIRS,
            HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_SLAB,
            HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_DOOR,
            HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_TRAP_DOOR,
            HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_WALL
        )
            .flatMap(map -> map.values().stream())
            .map(Supplier::get)
            .forEach(industrialGlassTagBuilder::add);
    }

    private void addIndustrialGlassPaneBlocks() {
        var industrialGlassPaneTagBuilder = getOrCreateTagBuilder(HumanBlockTags.INDUSTRIAL_GLASS_PANE);

        industrialGlassPaneTagBuilder.add(HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS_PANE.get());
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS_PANE.values()
            .stream()
            .map(Supplier::get)
            .forEach(industrialGlassPaneTagBuilder::add);
    }

    private void addIndustrialGlassFullBlocks() {
        var industrialGlassBlockTagBuilder = getOrCreateTagBuilder(HumanBlockTags.INDUSTRIAL_GLASS_BLOCK);

        industrialGlassBlockTagBuilder.add(HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS.get());
        HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS.values()
            .stream()
            .map(Supplier::get)
            .forEach(industrialGlassBlockTagBuilder::add);
    }

    private void addIndustrialConcreteBlocks() {
        var industrialConcreteTagBuilder = getOrCreateTagBuilder(HumanBlockTags.INDUSTRIAL_CONCRETE);

        Stream.of(
            HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE,
            HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE_SLAB,
            HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE_STAIRS,
            HumanIndustrialConcreteBlocks.DYE_COLOR_TO_INDUSTRIAL_CONCRETE_WALL
        )
            .map(Map::values)
            .flatMap(Collection::stream)
            .map(Supplier::get)
            .forEach(industrialConcreteTagBuilder::add);
    }

    private void addFerroaluminumBlocks() {
        getOrCreateTagBuilder(HumanBlockTags.FERROALUMINUM)
            .add(
                HumanFerroaluminumBlocks.CHISELED_FERROALUMINUM.get(),
                HumanFerroaluminumBlocks.CUT_FERROALUMINUM.get(),
                HumanFerroaluminumBlocks.CUT_FERROALUMINUM_SLAB.get(),
                HumanFerroaluminumBlocks.CUT_FERROALUMINUM_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_BLOCK.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_BUTTON.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_CHAIN_FENCE.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_COLUMN.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_DOOR.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_SIDING_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_FASTENED_STANDING_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_GRATE.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_GRATE_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_GRATE_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_PLATING.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_PLATING_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_PLATING_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_PRESSURE_PLATE.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_SIDING.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_SIDING_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_SIDING_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_STANDING.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_STANDING_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_STANDING_STAIRS.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_TRAP_DOOR.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_TREAD.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_TREAD_SLAB.get(),
                HumanFerroaluminumBlocks.FERROALUMINUM_TREAD_STAIRS.get()
            );
    }

    private void addConcreteBlocks() {
        var concreteTagBuilder = getOrCreateTagBuilder(HumanBlockTags.CONCRETE);

        Stream.of(
            HumanBlocks.DYE_COLOR_TO_CONCRETE_SLAB,
            HumanBlocks.DYE_COLOR_TO_CONCRETE_STAIRS
        )
            .map(Map::values)
            .flatMap(Collection::stream)
            .map(Supplier::get)
            .forEach(concreteTagBuilder::add);
    }

    private void addCommonBlockTags() {
        getOrCreateTagBuilder(CommonBlockTags.CHESTS)
            .setReplace(false)
            .add(
                HumanBlocks.AMMO_CHEST.get(),
                HumanBlocks.LEAD_CHEST.get()
            );

        getOrCreateTagBuilder(CommonBlockTags.ORES)
            .setReplace(false)
            .addTag(HumanCommonBlockTags.ORES_ALUMINUM)
            .addTag(HumanCommonBlockTags.ORES_AUTUNITE)
            .addTag(HumanCommonBlockTags.ORES_LEAD)
            .addTag(HumanCommonBlockTags.ORES_LITHIUM)
            .addTag(HumanCommonBlockTags.ORES_MONAZITE)
            .addTag(HumanCommonBlockTags.ORES_TITANIUM)
            .addTag(HumanCommonBlockTags.ORES_ZINC);

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_ALUMINUM)
            .setReplace(false)
            .addTag(HumanCommonBlockTags.ORES_BAUXITE);

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_AUTUNITE)
            .setReplace(false)
            .add(CoreBlocks.AUTUNITE_ORE.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_BAUXITE)
            .setReplace(false)
            .add(CoreBlocks.BAUXITE_ORE.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_GALENA)
            .setReplace(false)
            .add(CoreBlocks.GALENA_ORE.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_LEAD)
            .setReplace(false)
            .addTag(HumanCommonBlockTags.ORES_GALENA);

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_LITHIUM)
            .setReplace(false)
            .add(CoreBlocks.LITHIUM_ORE.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_MONAZITE)
            .setReplace(false)
            .add(CoreBlocks.MONAZITE_ORE.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_TITANIUM)
            .setReplace(false)
            .add(CoreBlocks.DEEPSLATE_TITANIUM_ORE.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.ORES_ZINC)
            .setReplace(false)
            .add(CoreBlocks.ZINC_ORE.get())
            .add(CoreBlocks.DEEPSLATE_ZINC_ORE.get());

        getOrCreateTagBuilder(CommonBlockTags.STORAGE_BLOCKS)
            .setReplace(false)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_ALUMINUM)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_BRASS)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_FERROALUMINUM)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_LEAD)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_ALUMINUM)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_LEAD)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_TITANIUM)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_ZINC)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_STEEL)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_TITANIUM)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_URANIUM)
            .addTag(HumanCommonBlockTags.STORAGE_BLOCKS_ZINC);

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_ALUMINUM)
            .setReplace(false)
            .add(CoreBlocks.ALUMINUM_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_BRASS)
            .setReplace(false)
            .add(CoreBlocks.BRASS_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_FERROALUMINUM)
            .setReplace(false)
            .add(HumanFerroaluminumBlocks.FERROALUMINUM_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_LEAD)
            .setReplace(false)
            .add(CoreBlocks.LEAD_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_ALUMINUM)
            .setReplace(false)
            .add(CoreBlocks.RAW_BAUXITE_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_LEAD)
            .setReplace(false)
            .add(CoreBlocks.RAW_GALENA_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_TITANIUM)
            .setReplace(false)
            .add(CoreBlocks.RAW_TITANIUM_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_RAW_ZINC)
            .setReplace(false)
            .add(CoreBlocks.RAW_ZINC_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_STEEL)
            .setReplace(false)
            .add(HumanSteelBlocks.STEEL_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_TITANIUM)
            .setReplace(false)
            .add(HumanTitaniumBlocks.TITANIUM_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_URANIUM)
            .setReplace(false)
            .add(CoreBlocks.URANIUM_BLOCK.get());

        getOrCreateTagBuilder(HumanCommonBlockTags.STORAGE_BLOCKS_ZINC)
            .setReplace(false)
            .add(CoreBlocks.ZINC_BLOCK.get());
    }

    private void addCompatibilityBlockTags() {
        getOrCreateTagBuilder(foreignBlockTag("avp_alien", "acid_immune"))
            .addTag(HumanBlockTags.INDUSTRIAL_GLASS)
            .addTag(HumanBlockTags.PLASTIC);

        getOrCreateTagBuilder(foreignBlockTag("avp_alien", "xenomorph_immune"))
            .addTag(HumanBlockTags.INDUSTRIAL_CONCRETE)
            .addTag(HumanBlockTags.INDUSTRIAL_GLASS)
            .addTag(HumanBlockTags.PLASTIC);

        var gigeresqueAcidResistant = getOrCreateTagBuilder(foreignBlockTag("gigeresque", "acid_resistant"))
            .addTag(HumanBlockTags.COMPOSITE)
            .addTag(HumanBlockTags.INDUSTRIAL_GLASS)
            .addTag(HumanBlockTags.PLASTIC);

        // [stated] Oct 3: composite stands up to xenomorph acid three times longer than steel.
        var acidResistant3x = getOrCreateTagBuilder(HumanBlockTags.ACID_RESISTANT_3X)
            .addTag(HumanBlockTags.COMPOSITE);

        // [stated] Sep 28: the USCM base set is built of composite, so it resists acid exactly like the composite
        // blocks.
        com.human.common.registry.init.block.HumanUscmBlocks.ALL.forEach(block -> {
            acidResistant3x.add(block.get());
            gigeresqueAcidResistant.add(block.get());
        });
    }

    /**
     * Builds a TagKey owned by ANOTHER mod from its raw id, instead of importing that mod's tag class.
     * <p>
     * Datagen only ever needs the tag's IDENTITY to write a JSON file, never the foreign class - and importing it made
     * this provider fail with NoClassDefFoundError whenever the sibling mod was absent from the DATAGEN runtime
     * classpath (it is compile-only here). Raw ids keep these compatibility tags working no matter which siblings are
     * present, and an unused tag file for an absent mod is simply inert data.
     * </p>
     */
    private static TagKey<Block> foreignBlockTag(String namespace, String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(namespace, path));
    }
}
