package com.human;

import com.blib.api.BLibAPI;
import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.blib.api.common.mod.v1.BLibMod;
import com.human.common.data.HumanReloadListeners;
import com.human.common.data.fixer.migration.HumanDataMigrations;
import com.human.common.gameplay.entity.living.human.marine.ai.MarineGOAP;
import com.human.common.gameplay.gene.Genes;
import com.human.common.gameplay.power.PowerSystem;
import com.human.common.gameplay.worldgen.biome.NukedAshPlacement;
import com.human.common.gameplay.worldgen.structure.HumanCommissaryVillagerHouseInjector;
import com.human.common.network.HumanPacketDirectionRegistry;
import com.human.common.network.HumanServerPacketHandlerRegistry;
import com.human.common.property.HumanPropertyAccess;
import com.human.common.registry.GeneBonusDataRegistry;
import com.human.common.registry.init.HumanArmorMaterials;
import com.human.common.registry.init.HumanBlockEntityTypes;
import com.human.common.registry.init.HumanBlocks;
import com.human.common.registry.init.HumanCauldronInteractions;
import com.human.common.registry.init.HumanCommands;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.HumanDataSyncKeys;
import com.human.common.registry.init.HumanEntitySpawns;
import com.human.common.registry.init.HumanEntityTypes;
import com.human.common.registry.init.HumanFluids;
import com.human.common.registry.init.HumanFuels;
import com.human.common.registry.init.HumanMenuTypes;
import com.human.common.registry.init.HumanMobEffects;
import com.human.common.registry.init.HumanRecipes;
import com.human.common.registry.init.HumanSoundEvents;
import com.human.common.registry.init.HumanStructureTypes;
import com.human.common.registry.init.HumanVillagerPoiTypes;
import com.human.common.registry.init.HumanVillagerProfessions;
import com.human.common.registry.init.HumanVillagerTrades;
import com.human.common.registry.init.block.CoreBlocks;
import com.human.common.registry.init.block.HumanFerroaluminumBlocks;
import com.human.common.registry.init.block.HumanIndustrialConcreteBlocks;
import com.human.common.registry.init.block.HumanIndustrialGlassBlocks;
import com.human.common.registry.init.block.HumanPaddingBlocks;
import com.human.common.registry.init.block.HumanPlasticBlocks;
import com.human.common.registry.init.block.HumanSteelBlocks;
import com.human.common.registry.init.block.HumanTitaniumBlocks;
import com.human.common.registry.init.creative_mode_tab.HumanCreativeModeTabs;
import com.human.common.registry.init.item.HumanArmorItems;
import com.human.common.registry.init.item.HumanBlockItems;
import com.human.common.registry.init.item.HumanGunItems;
import com.human.common.registry.init.item.HumanItems;
import com.human.common.registry.init.item.HumanSpawnEggItems;
import com.human.common.registry.init.item.block.HumanFerroaluminumBlockItems;
import com.human.common.registry.init.item.block.HumanIndustrialConcreteBlockItems;
import com.human.common.registry.init.item.block.HumanIndustrialGlassBlockItems;
import com.human.common.registry.init.item.block.HumanPaddingBlockItems;
import com.human.common.registry.init.item.block.HumanPlasticBlockItems;
import com.human.common.registry.init.item.block.HumanSteelBlockItems;
import com.human.common.registry.init.item.block.HumanTitaniumBlockItems;
import com.human.common.registry.key.HumanVillagerGiftKeys;
import com.human.common.registry.tag.HumanItemTags;
import com.human.mixin.GiveGiftToHeroAccessor;
import com.human.util.NuclearExplosionUtil;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Human {

    public static final String MOD_ID = "avp_human";

    public static final BLibMod MOD = BLibAPI.createMod(MOD_ID);

    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final NukedAshPlacement NUKED_ASH_PLACEMENT = new NukedAshPlacement();

    public static void initialize() {
        LOGGER.info("Initializing AVP (Human) for mod loader '{}'", BLibAPI.getModLoaderType());

        HumanPropertyAccess.INSTANCE.save();

        MOD.initialize(Human::runInitialization);
    }

    private static void runInitialization() {
        HumanSoundEvents.initialize();
        HumanArmorMaterials.initialize();
        HumanDataComponents.initialize();
        HumanEntityTypes.initialize();

        // Blocks. The fluids must exist first: the latex liquid block's constructor takes the source fluid.
        HumanFluids.initialize();
        CoreBlocks.initialize();
        HumanBlocks.initialize();
        HumanFerroaluminumBlocks.initialize();
        HumanIndustrialConcreteBlocks.initialize();
        HumanIndustrialGlassBlocks.initialize();
        HumanPaddingBlocks.initialize();
        HumanPlasticBlocks.initialize();
        HumanSteelBlocks.initialize();
        com.human.common.registry.init.block.HumanCompositeBlocks.initialize();
        HumanTitaniumBlocks.initialize();

        HumanBlockEntityTypes.initialize();

        // Items
        HumanItems.initialize();
        HumanGunItems.initialize();
        HumanBlockItems.initialize();
        HumanFerroaluminumBlockItems.initialize();
        HumanIndustrialConcreteBlockItems.initialize();
        HumanIndustrialGlassBlockItems.initialize();
        HumanPaddingBlockItems.initialize();
        HumanPlasticBlockItems.initialize();
        HumanSpawnEggItems.initialize();

        HumanSteelBlockItems.initialize();
        com.human.common.registry.init.item.block.HumanCompositeBlockItems.initialize();
        HumanTitaniumBlockItems.initialize();
        // Storage crates and containers: blocks, items, block entity, menu, item component, tab, packets.
        com.human.common.registry.init.HumanCrates.initialize();
        com.human.common.registry.init.HumanFabrication.initialize();
        // The Cosmetic Crafter and its furniture catalogue.
        com.human.common.registry.init.HumanCosmetics.initialize();
        // The human head (drops from humans with their own skin).
        com.human.common.registry.init.HumanHeads.initialize();
        // Quarry: the terminal (three editions) and the frame block.
        com.human.common.registry.init.HumanQuarry.initialize();
        // Plastic facades (BLib facade shapes).
        com.human.common.registry.init.HumanFacades.initialize();
        // Panel Padding Murals (3x3 self-joining).
        com.human.common.registry.init.block.HumanMuralBlocks.initialize();
        // The lab aquarium.
        com.human.common.registry.init.HumanAquarium.initialize();
        // The chem line (xeno acids and gas tanks), then the vaporizer, whose logic names the tanks.
        com.human.common.registry.init.HumanChemicals.initialize();
        com.human.common.registry.init.HumanVaporizer.initialize();
        // The distributor (fog machine), after the vaporizer: it reads the same liquid-to-vapor table.
        com.human.common.registry.init.HumanDistributor.initialize();
        // The Uranium Processor and its W-Y / USCM editions.
        com.human.common.registry.init.HumanUraniumProcessor.initialize();
        // The Machinist: workbench, outfit and profession.
        com.human.common.registry.init.HumanMachinist.initialize();
        // The Geologist: Geology Table, its recipes, the geode, outfit and profession.
        com.human.common.registry.init.HumanGeologist.initialize();
        // The Cryotech: Cryo Station, outfit and profession.
        com.human.common.registry.init.HumanCryotech.initialize();
        // The USCM base building set (blocks, items, locker block entity).
        com.human.common.registry.init.block.HumanUscmBlocks.initialize();
        // The W-Y building set (blocks, items, W-Y locker block entity).
        com.human.common.registry.init.block.HumanWyBlocks.initialize();
        // Creative test blocks (battery, fluid tank).
        com.human.common.registry.init.HumanCreativeBlocks.initialize();
        // The Building Better Worlds manuals.
        com.human.common.registry.init.HumanManuals.initialize();
        com.human.common.registry.init.HumanMetalFixtures.initialize();
        // Metal signs and hanging signs.
        com.human.common.registry.init.HumanSigns.initialize();
        com.human.common.registry.init.HumanParticles.initialize();
        // Villagers
        HumanVillagerPoiTypes.initialize();
        HumanVillagerProfessions.initialize();
        HumanVillagerTrades.initialize();

        HumanDataSyncKeys.initialize();

        HumanPacketDirectionRegistry.initialize();
        HumanServerPacketHandlerRegistry.initialize();
        HumanMenuTypes.initialize();
        HumanMobEffects.initialize();

        HumanArmorItems.initialize();
        HumanRecipes.initialize();

        HumanEntitySpawns.initialize();
        HumanFuels.initialize();
        com.human.common.registry.init.HumanCompostables.initialize();

        HumanCreativeModeTabs.initialize();

        HumanCommands.initialize();
        // The settings screen (/avp human settings).
        com.human.common.settings.HumanSettings.register();

        HumanStructureTypes.initialize();

        // AI
        Genes.initialize();
        MarineGOAP.initialize();

        // Listeners / Events
        HumanReloadListeners.initialize();

        HumanDataMigrations.initialize();

        MOD.events().postLevelTick().register(Human::tickMarinePatrolSpawner);
        MOD.events().postLevelTick().register(Human::tickNukeAshPlacement);
        MOD.events().postLevelTick().register(Human::tickPowerSystem);
        MOD.events().postLevelTick().register(NuclearExplosionUtil::resumeUnfinishedExplosions);
        MOD.events().postLevelTick().register(com.human.common.gameplay.block.tank.FluidTankBlockEntity::flushSyncs);
        MOD.events().postLevelTick().register(com.human.common.gameplay.freeze.FrozenSolid::tickLevel);
        // Re-forms multiblocks a rotated structure placed, once all their blocks are loaded.
        MOD.events().postLevelTick().register(com.human.common.gameplay.worldgen.structure.StructureReforms::tick);

        // BLib's shared capture and freeze rules: avp_human's frozen state, and the capture cord as a hold.
        com.blib.api.common.capture.v1.FreezeRules.registerFrozenCheck(com.human.common.gameplay.freeze.FrozenSolid::isFrozen);
        com.blib.api.common.capture.v1.CaptureRules.registerBinding(new com.blib.api.common.capture.v1.CaptureRules.Binding() {

            @Override
            public boolean holds(net.minecraft.world.entity.Mob mob) {
                return com.human.common.gameplay.item.CaptureCordTether.isHeld(mob);
            }

            @Override
            public void breakOut(net.minecraft.world.entity.Mob mob) {
                com.human.common.gameplay.item.CaptureCordTether.breakOut(mob);
            }
        });
        MOD.events().onEntityTick().register(Human::applyFullArmorSetBonuses);
        MOD.events().onTagsUpdated().register(($1, $2) -> GeneBonusDataRegistry.rebuildLookupMappings());
        // Harvest products can name mob and item tags, so their per-mob answers are rebuilt when tags change.
        MOD.events().onTagsUpdated().register(($1, $2) -> com.human.common.gameplay.harvest.HarvestProducts.clearCache());
        // Common setup, not runInitialization: on Fabric BLib defers every registration, so holders are still unbound
        // anywhere in runInitialization. CauldronInteraction maps are keyed by the real Item instance.
        MOD.events().onCommonSetup().register(HumanCauldronInteractions::initialize);

        MOD.events().onServerStarting().register(HumanCommissaryVillagerHouseInjector::inject);
        // The power grids hold block entities, which hold their level; without this a closed single-player world stays
        // in
        // memory for the rest of the session.
        MOD.events().onServerStopped().register(server -> com.human.common.gameplay.power.PowerSystem.clear());
        MOD.events().onServerStopped().register(server -> com.human.common.gameplay.quarry.QuarryDigSeal.clearAll());
        MOD.events().onServerStopped().register(server -> com.human.common.gameplay.block.tank.FluidTankBlockEntity.clearPendingSyncs());
        MOD.events().onServerStopped().register(server -> {
            com.human.common.gameplay.entity.living.human.soldier.HumanFactionRelations.clear();
            com.human.common.gameplay.item.CaptureCordTether.clear();
            com.human.common.gameplay.worldgen.structure.StructureReforms.clear();
            com.human.common.gameplay.fluid.pipe.FluidPipeSystem.clear();
            com.human.common.gameplay.item.pipe.ItemPipeSystem.clear();
            com.human.common.gameplay.item.gun.attack.projectile.ChemBlastGunAttackAction.clear();
            com.human.common.gameplay.item.gun.GunAccuracyState.clear();
            com.human.util.NuclearExplosionUtil.forgetServer();
        });
        MOD.events().onServerStopped().register(server -> com.human.common.gameplay.gene.machine.storage.GeneStorageNetwork.clear());
        MOD.events().onServerStarting().register(Human::injectVillagerGifts);
        // What every mob can drop (the specimen jar's organic test) is read at server start and after each datapack
        // reload,
        // never on a player's click.
        MOD.events().onServerStarted().register(com.human.common.gameplay.gene.LootGenes::serverStarted);
        MOD.events().onServerStopped().register(server -> com.human.common.gameplay.gene.LootGenes.serverStopped());
        MOD.events()
            .onTagsUpdated()
            .register((registryAccess, fromClientPacket) -> com.human.common.gameplay.gene.LootGenes.tagsUpdated(fromClientPacket));
    }

    /**
     * Adds a 20-tick set effect and tops it up only when within 5 ticks of ending; re-adding it every tick sent an
     * effect update 20 times a second. A stronger or longer one from elsewhere (a potion) is left alone.
     */
    private static void keepSetEffect(LivingEntity entity, net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
        var current = entity.getEffect(effect);

        if (current == null || current.getAmplifier() <= 0 && current.endsWithin(5)) {
            entity.addEffect(new MobEffectInstance(effect, 20, 0, true, false, true));
        }
    }

    private static void applyFullArmorSetBonuses(Entity entity) {
        if (entity.level().isClientSide || !(entity instanceof LivingEntity livingEntity)) {
            return;
        }

        // Runs for every living entity every tick; nearly all of them wear no helmet, so one emptiness check skips the
        // tag
        // lookups below.
        if (livingEntity.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
            return;
        }

        if (BLibEntityPredicates.hasFullArmorSetMatching(livingEntity, itemStack -> itemStack.is(HumanItemTags.WY_APE_ARMOR))) {
            keepSetEffect(livingEntity, MobEffects.FIRE_RESISTANCE);
            // The weight of the plate, like the MK50. Short and topped up, so it lapses within a second of a piece
            // coming off.
            keepSetEffect(livingEntity, MobEffects.MOVEMENT_SLOWDOWN);
        }

        var supplyAir = false;

        if (BLibEntityPredicates.hasFullArmorSetMatching(livingEntity, itemStack -> itemStack.is(HumanItemTags.MK50_ARMOR))) {
            keepSetEffect(livingEntity, MobEffects.MOVEMENT_SLOWDOWN);
            supplyAir = true;
        } else if (BLibEntityPredicates.hasFullArmorSetMatching(livingEntity, itemStack -> itemStack.is(HumanItemTags.PRESSURE_ARMOR))) {
            supplyAir = true;
        }

        if (supplyAir) {
            var newAirSupply = Math.min(livingEntity.getAirSupply() + 4, livingEntity.getMaxAirSupply());
            livingEntity.setAirSupply(newAirSupply);
        }
    }

    private static void injectVillagerGifts(MinecraftServer minecraftServer) {
        var gifts = GiveGiftToHeroAccessor.getGifts();
        gifts.put(HumanVillagerProfessions.COMMISSARY.get(), HumanVillagerGiftKeys.COMMISSARY_GIFT_LOOT_TABLE);
    }

    private static void tickMarinePatrolSpawner(Level level) {
        if (!level.isClientSide && level.dimension() == Level.OVERWORLD) {
            var serverLevel = (ServerLevel) level;

            // Every patrol, from the one list in SoldierPatrols.
            com.human.common.gameplay.level.patrol.SoldierPatrols.tick(serverLevel);
        }
    }

    private static void tickNukeAshPlacement(Level level) {
        if (!level.isClientSide) {
            Human.NUKED_ASH_PLACEMENT.tick((ServerLevel) level);
        }
    }

    private static void tickPowerSystem(Level level) {
        if (!level.isClientSide) {
            PowerSystem.get((ServerLevel) level).tick(level);
            // The fluid pipe networks, after the power grid.
            com.human.common.gameplay.fluid.pipe.FluidPipeSystem.get((ServerLevel) level).tick((ServerLevel) level);
            com.human.common.gameplay.item.pipe.ItemPipeSystem.get((ServerLevel) level).tick((ServerLevel) level);
        }
    }
}
