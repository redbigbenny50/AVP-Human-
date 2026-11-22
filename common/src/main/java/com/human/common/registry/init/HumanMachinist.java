package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.block.property.HumanBlockProperties;
import com.human.common.gameplay.entity.living.human.colonist.ColonistProfessions;
import com.human.common.gameplay.machinist.MachinistProfession;
import com.human.common.gameplay.machinist.MachinistWorkbenchBlock;
import com.human.common.gameplay.machinist.MachinistWorkbenchBlockEntity;
import com.human.common.gameplay.machinist.MachinistWorkbenchMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * [stated] Nov 16 - the Machinist: his workbench, his outfit, his profession. Registered from {@code Human}'s setup,
 * after the machines it lists.
 */
public final class HumanMachinist {

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = Human.MOD.registries()
        .create(BuiltInRegistries.BLOCK_ENTITY_TYPE);

    private static final BLibRegistry<MenuType<?>> MENUS = Human.MOD.registries().create(BuiltInRegistries.MENU);

    public static final BLibHolder<Block> WORKBENCH = BLOCKS.createHolder(
        "machinist_workbench",
        // Steel, like the electronics workstation.
        () -> new MachinistWorkbenchBlock(HumanBlockProperties.STEEL.build())
    );

    public static final BLibHolder<Item> WORKBENCH_ITEM = ITEMS.createHolder(
        "machinist_workbench",
        () -> new BlockItem(WORKBENCH.get(), new Item.Properties())
    );

    public static final BLibHolder<BlockEntityType<MachinistWorkbenchBlockEntity>> WORKBENCH_BLOCK_ENTITY = BLOCK_ENTITY_TYPES
        .createHolder(
            "machinist_workbench",
            () -> BlockEntityType.Builder.of(MachinistWorkbenchBlockEntity::new, WORKBENCH.get()).build(null)
        );

    /**
     * Typed as the workstation's menu (it IS one, with the workbench's lists) so the workbench's screen - the
     * workstation's screen with other tabs - can be registered for it.
     */
    public static final BLibHolder<MenuType<com.human.common.gameplay.menu.workstation.ElectronicsWorkstationMenu>> WORKBENCH_MENU =
        MENUS.createHolder(
            "machinist_workbench",
            () -> new MenuType<com.human.common.gameplay.menu.workstation.ElectronicsWorkstationMenu>(
                MachinistWorkbenchMenu::new,
                FeatureFlagSet.of()
            )
        );

    /**
     * [stated] Nov 16 - the outfit: work coveralls like a colony mechanic's, sleeves rolled, a tool belt with a wrench,
     * a hammer and a pouch, and a welding mask flipped up on his head. Leather-grade, worn by the colonist, never
     * dropped.
     */
    public static final BLibHolder<Item> WELDING_MASK = ITEMS.createHolder(
        "machinist_welding_mask",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.HELMET,
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(5))
        )
    );

    public static final BLibHolder<Item> COVERALLS = ITEMS.createHolder(
        "machinist_coveralls",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.CHESTPLATE,
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(5))
        )
    );

    public static final BLibHolder<Item> COVERALL_LEGS = ITEMS.createHolder(
        "machinist_coverall_legs",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.LEGGINGS,
            new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(5))
        )
    );

    private HumanMachinist() {}

    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
        BLOCK_ENTITY_TYPES.registerAll();
        MENUS.registerAll();
        ColonistProfessions.register(MachinistProfession.INSTANCE);
    }
}
