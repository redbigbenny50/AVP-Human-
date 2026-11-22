package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.block.property.HumanBlockProperties;
import com.human.common.gameplay.entity.living.human.colonist.ColonistProfessions;
import com.human.common.gameplay.geologist.GeologistProfession;
import com.human.common.gameplay.geologist.GeologyRecipe;
import com.human.common.gameplay.geologist.GeologyTableBlock;
import com.human.common.gameplay.geologist.GeologyTableBlockEntity;
import com.human.common.gameplay.geologist.GeologyTableMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * [stated] Nov 17 - the Geologist: his Geology Table, its recipes, the geode, his outfit and his profession. Registered
 * from {@code Human}'s setup, after the Machinist.
 */
public final class HumanGeologist {

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = Human.MOD.registries()
        .create(BuiltInRegistries.BLOCK_ENTITY_TYPE);

    private static final BLibRegistry<MenuType<?>> MENUS = Human.MOD.registries().create(BuiltInRegistries.MENU);

    private static final BLibRegistry<RecipeType<?>> RECIPE_TYPES = Human.MOD.registries().create(BuiltInRegistries.RECIPE_TYPE);

    private static final BLibRegistry<RecipeSerializer<?>> RECIPE_SERIALIZERS = Human.MOD.registries()
        .create(BuiltInRegistries.RECIPE_SERIALIZER);

    public static final BLibHolder<Block> TABLE = BLOCKS.createHolder(
        "geology_table",
        // Steel, like the other workstations.
        () -> new GeologyTableBlock(HumanBlockProperties.STEEL.build())
    );

    public static final BLibHolder<Item> TABLE_ITEM = ITEMS.createHolder(
        "geology_table",
        () -> new BlockItem(TABLE.get(), new Item.Properties())
    );

    public static final BLibHolder<BlockEntityType<GeologyTableBlockEntity>> TABLE_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.createHolder(
        "geology_table",
        () -> BlockEntityType.Builder.of(GeologyTableBlockEntity::new, TABLE.get()).build(null)
    );

    public static final BLibHolder<MenuType<GeologyTableMenu>> TABLE_MENU = MENUS.createHolder(
        "geology_table",
        () -> new MenuType<GeologyTableMenu>(GeologyTableMenu::new, FeatureFlagSet.of())
    );

    /** The table's assaying, sieving and cracking - see {@link GeologyRecipe}. */
    public static final BLibHolder<RecipeType<GeologyRecipe>> GEOLOGY_TYPE = RECIPE_TYPES.createHolder("geology", () -> new RecipeType<>() {

        @Override
        public String toString() {
            return "geology";
        }
    });

    public static final BLibHolder<RecipeSerializer<GeologyRecipe>> GEOLOGY_SERIALIZER = RECIPE_SERIALIZERS.createHolder(
        "geology",
        GeologyRecipe.Serializer::new
    );

    /** [stated] Nov 17 - found now and then by sieving gravel and sand; the Geology Table cracks it open. */
    public static final BLibHolder<Item> GEODE = ITEMS.createHolder("geode", () -> new Item(new Item.Properties()));

    /** [stated] Nov 17 - the outfit, leather-grade like the other colonists', worn by the colonist, never dropped. */
    public static final BLibHolder<Item> HARD_HAT = ITEMS.createHolder(
        "geologist_hard_hat",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.HELMET,
            new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(5))
        )
    );

    public static final BLibHolder<Item> COAT = ITEMS.createHolder(
        "geologist_coat",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.CHESTPLATE,
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(5))
        )
    );

    public static final BLibHolder<Item> TROUSERS = ITEMS.createHolder(
        "geologist_trousers",
        () -> new ArmorItem(
            ArmorMaterials.LEATHER,
            ArmorItem.Type.LEGGINGS,
            new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(5))
        )
    );

    private HumanGeologist() {}

    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
        BLOCK_ENTITY_TYPES.registerAll();
        MENUS.registerAll();
        RECIPE_TYPES.registerAll();
        RECIPE_SERIALIZERS.registerAll();
        ColonistProfessions.register(GeologistProfession.INSTANCE);
    }
}
