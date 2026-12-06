package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.block.property.HumanBlockProperties;
import com.human.common.gameplay.cryotech.CryoStationBlock;
import com.human.common.gameplay.cryotech.CryoStationMenu;
import com.human.common.gameplay.cryotech.CryotechProfession;
import com.human.common.gameplay.entity.living.human.colonist.ColonistProfessions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * [stated] Dec 2 - the Cryotech: his Cryo Station, his outfit and his profession. Registered from {@code Human}'s
 * setup, after the Geologist.
 */
public final class HumanCryotech {

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibRegistry<MenuType<?>> MENUS = Human.MOD.registries().create(BuiltInRegistries.MENU);

    /** The Cryotech's job site. Steel, like the other workstations. */
    public static final BLibHolder<Block> STATION = BLOCKS.createHolder(
        "cryo_station",
        () -> new CryoStationBlock(HumanBlockProperties.STEEL.build())
    );

    public static final BLibHolder<Item> STATION_ITEM = ITEMS.createHolder(
        "cryo_station",
        () -> new BlockItem(STATION.get(), new Item.Properties())
    );

    public static final BLibHolder<MenuType<CryoStationMenu>> STATION_MENU = MENUS.createHolder(
        "cryo_station",
        () -> new MenuType<CryoStationMenu>(CryoStationMenu::new, FeatureFlagSet.of())
    );

    /**
     * [stated] Dec 2 - the outfit: "a lab coat think black gloves maybe red google". Leather-grade like the other
     * colonists', worn by the colonist, never dropped.
     */
    public static final BLibHolder<Item> GOGGLES = ITEMS.createHolder(
        "cryotech_goggles",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.HELMET,
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(5))
        )
    );

    public static final BLibHolder<Item> COAT = ITEMS.createHolder(
        "cryotech_coat",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.CHESTPLATE,
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(5))
        )
    );

    public static final BLibHolder<Item> COAT_TAILS = ITEMS.createHolder(
        "cryotech_coat_tails",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.LEGGINGS,
            new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(5))
        )
    );

    private HumanCryotech() {}

    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
        MENUS.registerAll();
        ColonistProfessions.register(CryotechProfession.INSTANCE);
    }
}
