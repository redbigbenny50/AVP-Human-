package com.human.common.data.loot;

import com.human.common.registry.init.item.HumanItems;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;

/**
 * Blueprints added to vanilla structures, shared by both loaders and the Blueprint Locations viewer tab. The F903WE
 * rifle blueprint is a pool of its own in ocean ruin chests ({@value #BIG_RUIN_CHANCE} big, {@value #SMALL_RUIN_CHANCE}
 * small) and one more entry in trail ruins' rare archaeology pool (about 1 in 13). It must go in that existing pool:
 * brushing keeps only a roll's first item, so an extra pool would never drop. The M42A3 sniper blueprint is a pool in
 * pillager outpost chests ({@value #PILLAGER_OUTPOST_CHANCE}).
 */
public final class HumanVanillaLoot {

    public static final float BIG_RUIN_CHANCE = 0.10F;

    public static final float SMALL_RUIN_CHANCE = 0.05F;

    public static final float PILLAGER_OUTPOST_CHANCE = 0.10F;

    private HumanVanillaLoot() {}

    /** Extra pools for chest tables. */
    public static List<LootPool.Builder> extraPools(ResourceKey<LootTable> key) {
        if (key.equals(BuiltInLootTables.UNDERWATER_RUIN_BIG)) {
            return List.of(blueprint(HumanItems.BLUEPRINT_F903WE_RIFLE.get(), BIG_RUIN_CHANCE));
        }
        if (key.equals(BuiltInLootTables.UNDERWATER_RUIN_SMALL)) {
            return List.of(blueprint(HumanItems.BLUEPRINT_F903WE_RIFLE.get(), SMALL_RUIN_CHANCE));
        }
        if (key.equals(BuiltInLootTables.PILLAGER_OUTPOST)) {
            return List.of(blueprint(HumanItems.BLUEPRINT_M42A3_SNIPER_RIFLE.get(), PILLAGER_OUTPOST_CHANCE));
        }
        return List.of();
    }

    /** Extra weight-1 entries for the EXISTING pools of archaeology tables. */
    public static List<Item> extraArchaeologyEntries(ResourceKey<LootTable> key) {
        if (key.equals(BuiltInLootTables.TRAIL_RUINS_ARCHAEOLOGY_RARE)) {
            return List.of(HumanItems.BLUEPRINT_F903WE_RIFLE.get());
        }
        return List.of();
    }

    private static LootPool.Builder blueprint(Item blueprint, float chance) {
        return LootPool.lootPool()
            .setRolls(ConstantValue.exactly(1))
            .when(LootItemRandomChanceCondition.randomChance(chance))
            .add(LootItem.lootTableItem(blueprint));
    }
}
