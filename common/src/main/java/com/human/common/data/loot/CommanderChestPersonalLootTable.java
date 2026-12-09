package com.human.common.data.loot;

import com.blib.api.common.loot.v1.condition.item.BLibLootItemModLoadedCondition;
import com.human.common.registry.init.item.HumanItems;
import com.human.common.registry.tag.HumanItemTags;
import com.human.compatibility.avp_alien.AVPAlien;
import com.human.compatibility.avp_predator.AVPPredator;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.TagEntry;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

import java.util.function.Function;

/**
 * Sibling mods' items are reached through a tag, not by name: one unknown item id fails the whole table's codec at
 * load, and avp_alien/avp_predator are optional. {@code BLibLootItemModLoadedCondition} only runs at loot time, so it
 * can't prevent that; it is kept so the pool doesn't roll when the mod is absent. Tag members are optional (see
 * HumanItemTagProvider). Don't switch to {@code TagEntry.expandTag}: expanded entries drop the set-count function.
 */
public class CommanderChestPersonalLootTable {

    public static final Function<HolderLookup.Provider, LootTable.Builder> LOOT_TABLE = provider -> LootTable.lootTable()
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(
                    LootItem.lootTableItem(Items.DIAMOND)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 3)))
                        .setWeight(25)
                )
        )
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(
                    LootItem.lootTableItem(Items.GOLD_INGOT)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 6)))
                        .setWeight(20)
                )
        )
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(
                    LootItem.lootTableItem(Items.EMERALD)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 3)))
                        .setWeight(15)
                )
        )
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(
                    LootItem.lootTableItem(HumanItems.BLUEPRINT_FLAMETHROWER_SEVASTOPOL.get())
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(1)))
                        .setWeight(3)
                )
        )
        .withPool(
            LootPool.lootPool()
                .when(BLibLootItemModLoadedCondition.isModLoaded(AVPAlien.MOD.id()))
                .setRolls(ConstantValue.exactly(1))
                .add(
                    TagEntry.tagContents(HumanItemTags.ALIEN_MUSIC_DISC_FRAGMENTS)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 8)))
                        .setWeight(10)
                )
        )
        .withPool(
            LootPool.lootPool()
                .when(BLibLootItemModLoadedCondition.isModLoaded(AVPPredator.MOD.id()))
                .setRolls(ConstantValue.exactly(1))
                .add(
                    TagEntry.tagContents(HumanItemTags.PREDATOR_MUSIC_DISC_FRAGMENTS)
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(1, 8)))
                        .setWeight(10)
                )
        )
        .withPool(
            LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1))
                .add(
                    TagEntry.tagContents(HumanItemTags.ALIEN_MUSIC_DISC_FRAGMENTS)
                        .when(BLibLootItemModLoadedCondition.isModLoaded(AVPAlien.MOD.id()))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4)))
                        .setWeight(1)
                )
                .add(
                    TagEntry.tagContents(HumanItemTags.PREDATOR_MUSIC_DISC_FRAGMENTS)
                        .when(BLibLootItemModLoadedCondition.isModLoaded(AVPPredator.MOD.id()))
                        .apply(SetItemCountFunction.setCount(UniformGenerator.between(2, 4)))
                        .setWeight(1)
                )
        );
}
