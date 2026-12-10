package com.human.fabric;

import com.human.Human;
import com.human.common.data.loot.LootTableModifiers;
import com.human.fabric.common.worldgen.WorldGen;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.loot.v3.LootTableSource;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;

public class HumanFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        // Order doesn't matter (the bridge is consulted at interaction time), but installing it first means a later
        // early return can't skip it.
        com.human.fabric.power.FabricItemEnergyBridge.install();
        // The FE adapter: cables see other mods' energy blocks.
        com.human.fabric.power.FabricExternalEnergy.install();
        // Fluid pipes reach other mods' fluid blocks.
        com.human.fabric.fluid.FabricPipeFluidAccess.install();
        com.human.fabric.fluid.FabricPipeItemAccess.install();
        com.human.fabric.quarry.FabricQuarryProtection.install();
        com.human.fabric.fluid.FabricFluidConnections.install();

        Human.initialize();

        // After registration: the universal canister as Fabric fluid storage, for other mods' tanks and pipes.
        com.human.fabric.fluid.FabricCanisterFluidStorage.register();
        // The battery pack and nuclear battery as Team Reborn Energy items.
        com.human.fabric.power.FabricBatteryEnergy.register();
        com.human.fabric.power.FabricCableEnergy.register();
        // Storage crates as item storage, for hoppers and other mods.
        com.human.fabric.storage.FabricCrateItemStorage.register();
        // The fabricator, cosmetic crafter and quarry terminal: their pipe ports, for other mods.
        com.human.fabric.storage.FabricPortItemStorage.register();
        // Fluid endpoints as blocks: the placed canister and all six tanks. Each face's rule comes from the endpoint.
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
            com.human.fabric.fluid.FabricFluidEndpointStorage::forSide,
            com.human.common.registry.init.HumanBlockEntityTypes.CANISTER.get()
        );
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
            com.human.fabric.fluid.FabricFluidEndpointStorage::forSide,
            com.human.common.registry.init.HumanBlockEntityTypes.FLUID_TANK.get()
        );
        // The cryotube controller takes cryofluid in through the port on its top.
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntity(
            com.human.fabric.fluid.FabricFluidEndpointStorage::forSide,
            com.human.common.registry.init.HumanBlockEntityTypes.CRYOTUBE_CONTROLLER.get()
        );
        // The machines with tanks: press and hydrator give fluid out of their bottom, the freezer takes it in on its
        // left.
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlockEntities(
            (blockEntity, direction) -> blockEntity instanceof com.human.common.gameplay.fluid.FluidEndpoint endpoint
                ? com.human.fabric.fluid.FabricFluidEndpointStorage.forSide(endpoint, direction)
                : null,
            com.human.common.registry.init.HumanBlockEntityTypes.ELECTRIC_PRESS.get(),
            com.human.common.registry.init.HumanBlockEntityTypes.ELECTRIC_HYDRATOR.get(),
            com.human.common.registry.init.HumanBlockEntityTypes.ELECTRIC_FREEZER.get(),
            // The vaporizer takes liquid in through the front of its bottom block.
            com.human.common.registry.init.HumanVaporizer.VAPORIZER_BLOCK_ENTITY.get(),
            // The distributor takes liquid in through its top.
            com.human.common.registry.init.HumanDistributor.DISTRIBUTOR_BLOCK_ENTITY.get(),
            // The Creative Fluid Tank, so pipes (ours ask through this API too) can feed or void through it.
            com.human.common.registry.init.HumanCreativeBlocks.CREATIVE_FLUID_TANK_BLOCK_ENTITY.get()
        );
        // The quarry terminal's liquid port: the top of its back-row counter-clockwise block (no block entity there),
        // resolved to the terminal's tank.
        net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage.SIDED.registerForBlocks(
            (level, pos, state, blockEntity, side) -> {
                var port = com.human.common.gameplay.quarry.QuarryTerminalBlock.liquidPort(level, pos, state, side);

                return port == null ? null : com.human.fabric.fluid.FabricFluidEndpointStorage.forSide(port, side);
            },
            com.human.common.registry.init.HumanQuarry.QUARRY_TERMINAL.get(),
            com.human.common.registry.init.HumanQuarry.WY_QUARRY_TERMINAL.get(),
            com.human.common.registry.init.HumanQuarry.USCM_QUARRY_TERMINAL.get()
        );

        // Shift + left-click with a canister places it as a block. SUCCESS on the client cancels the mining and still
        // sends the click to the server, where this same callback does the placing.
        net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register(
            (player, level, hand, pos, direction) -> com.human.common.gameplay.item.canister.CanisterPlacement.tryPlace(
                player,
                level,
                hand,
                pos,
                direction
            ) ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.PASS
        );

        // Every player gets Building Better Worlds Volume 1 once, existing players included.
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register(
            (handler, sender, server) -> com.human.common.gameplay.manual.ManualGrant.grantIfNeeded(handler.getPlayer())
        );

        // Core
        WorldGen.initialize();

        // Functionality
        LootTableEvents.MODIFY.register(HumanFabric::applyLootModifiers);
    }

    private static void applyLootModifiers(
        ResourceKey<LootTable> key,
        LootTable.Builder builder,
        LootTableSource source,
        HolderLookup.Provider provider
    ) {
        // Every table, a data pack's replacement included, as NeoForge's loot event does: the built-in-only check
        // meant a pack that replaced a vanilla table lost these on Fabric only.

        // Early-game loot
        LootTableModifiers.VILLAGE_LOOT_TABLE_MODIFIER.apply(key, builder);
        LootTableModifiers.EARLY_GAME_LOOT_TABLE_MODIFIER.apply(key, builder);

        // Mid-game loot
        LootTableModifiers.MID_GAME_LOOT_TABLE_MODIFIER.apply(key, builder);
        LootTableModifiers.NETHER_BRIDGE_LOOT_TABLE_MODIFIER.apply(key, builder);
        LootTableModifiers.BASTION_TREASURE_LOOT_TABLE_MODIFIER.apply(key, builder);

        // End-game loot
        LootTableModifiers.END_GAME_LOOT_TABLE_MODIFIER.apply(key, builder);

        // Spiders and cave spiders: a 20% cobweb.
        LootTableModifiers.SPIDER_COBWEB_LOOT_TABLE_MODIFIER.apply(key, builder);

        // The F903WE blueprint in ruins and the M42A3 in pillager outposts (HumanVanillaLoot): its own pool in ocean
        // ruin and pillager outpost chests, and an entry in the trail ruins' rare archaeology pool (brushing keeps
        // only the first item, so it must not be its own pool).
        for (var pool : com.human.common.data.loot.HumanVanillaLoot.extraPools(key)) {
            builder.withPool(pool);
        }
        var entries = com.human.common.data.loot.HumanVanillaLoot.extraArchaeologyEntries(key);
        if (!entries.isEmpty()) {
            builder.modifyPools(pool -> {
                for (var item : entries) {
                    pool.add(net.minecraft.world.level.storage.loot.entries.LootItem.lootTableItem(item));
                }
            });
        }
    }
}
