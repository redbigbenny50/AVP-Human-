package com.human.common.registry.init.block;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.block.padding.PanelPaddingMuralBlock;
import com.human.common.gameplay.block.property.HumanBlockProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

/**
 * ⭐ PANEL PADDING MURALS - one per colour, joining into 3x3 murals ({@link PanelPaddingMuralBlock}). [stated] Nov 3:
 * full blocks only, no slabs or stairs; Panel Padding itself stays as it is. Same properties as that colour's Panel
 * Padding. Recipes: 1-to-1 with Panel Padding of the same colour, both ways, in the stonecutter.
 */
public final class HumanMuralBlocks {

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final Map<DyeColor, BLibHolder<Block>> DYE_COLOR_TO_MURAL = new EnumMap<>(DyeColor.class);

    private static final Map<DyeColor, BLibHolder<Item>> DYE_COLOR_TO_MURAL_ITEM = new EnumMap<>(DyeColor.class);

    static {
        for (var color : DyeColor.values()) {
            var path = color.getName() + "_panel_padding_mural";
            BLibHolder<Block> block = BLOCKS.createHolder(
                path,
                () -> new PanelPaddingMuralBlock(HumanBlockProperties.DYE_COLOR_TO_PADDING_PROPERTIES.get(color).build())
            );
            DYE_COLOR_TO_MURAL.put(color, block);
            DYE_COLOR_TO_MURAL_ITEM.put(color, ITEMS.createHolder(path, () -> new BlockItem(block.get(), new Item.Properties())));
        }
    }

    private HumanMuralBlocks() {}

    public static Map<DyeColor, BLibHolder<Block>> blocks() {
        return Collections.unmodifiableMap(DYE_COLOR_TO_MURAL);
    }

    public static Map<DyeColor, BLibHolder<Item>> items() {
        return Collections.unmodifiableMap(DYE_COLOR_TO_MURAL_ITEM);
    }

    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
    }
}
