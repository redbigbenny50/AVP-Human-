package com.human.common.gameplay.recipe;

import com.human.common.registry.init.HumanRecipes;
import com.human.common.registry.init.block.HumanPlasticBlocks;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public class IndustrialFurnaceRecipe extends AbstractCookingRecipe {

    public static final Map<Item, Item> MELTING_RECIPES = new HashMap<>();

    /**
     * Melting recipes whose input is a tag, which {@code Map<Item, Item>} cannot hold. Used for resin, which comes from
     * the optional avp_alien in one block per strain; the tag lists them with {@code required: false} and is empty
     * without the mod.
     */
    public static final Map<TagKey<Item>, Supplier<Item>> MELTING_TAG_RECIPES = new LinkedHashMap<>();

    private static final float SPEED_MULTIPLIER = 0.5f; // half a regular furnace's time

    static {
        // Initialize melting recipes based on the provided list
        registerMeltingRecipe(Items.COBBLESTONE, Items.STONE);
        registerMeltingRecipe(Items.COBBLED_DEEPSLATE, Items.DEEPSLATE);
        registerMeltingRecipe(Items.WHITE_TERRACOTTA, Items.WHITE_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.ORANGE_TERRACOTTA, Items.ORANGE_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.MAGENTA_TERRACOTTA, Items.MAGENTA_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.LIGHT_BLUE_TERRACOTTA, Items.LIGHT_BLUE_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.YELLOW_TERRACOTTA, Items.YELLOW_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.LIME_TERRACOTTA, Items.LIME_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.PINK_TERRACOTTA, Items.PINK_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.GRAY_TERRACOTTA, Items.GRAY_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.LIGHT_GRAY_TERRACOTTA, Items.LIGHT_GRAY_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.CYAN_TERRACOTTA, Items.CYAN_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.PURPLE_TERRACOTTA, Items.PURPLE_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.BLUE_TERRACOTTA, Items.BLUE_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.BROWN_TERRACOTTA, Items.BROWN_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.GREEN_TERRACOTTA, Items.GREEN_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.RED_TERRACOTTA, Items.RED_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.BLACK_TERRACOTTA, Items.BLACK_GLAZED_TERRACOTTA);
        registerMeltingRecipe(Items.QUARTZ_BLOCK, Items.SMOOTH_QUARTZ);
        registerMeltingRecipe(Items.SANDSTONE, Items.SMOOTH_SANDSTONE);
        registerMeltingRecipe(Items.STONE, Items.SMOOTH_STONE);
        registerMeltingRecipe(Items.BASALT, Items.SMOOTH_BASALT);
        registerMeltingRecipe(Items.RED_SANDSTONE, Items.SMOOTH_RED_SANDSTONE);
        registerMeltingRecipe(Items.STONE_BRICKS, Items.CRACKED_STONE_BRICKS);
        registerMeltingRecipe(Items.DEEPSLATE_BRICKS, Items.CRACKED_DEEPSLATE_BRICKS);
        registerMeltingRecipe(Items.DEEPSLATE_TILES, Items.CRACKED_DEEPSLATE_TILES);
        registerMeltingRecipe(Items.POLISHED_BLACKSTONE_BRICKS, Items.CRACKED_POLISHED_BLACKSTONE_BRICKS);
        registerMeltingRecipe(Items.NETHER_BRICKS, Items.CRACKED_NETHER_BRICKS);
        registerMeltingRecipe(Items.WET_SPONGE, Items.SPONGE);
        registerMeltingRecipe(Items.SAND, Items.GLASS);
        registerMeltingRecipe(Items.RED_SAND, Items.GLASS);
        registerMeltingRecipe(Items.MUD, Items.CLAY);
        registerMeltingRecipe(Items.CLAY, Items.TERRACOTTA);

        // Every strain's resin block cooks to green plastic, the same result as the resin balls' long route. Registered
        // here rather than in the datagen provider, whose builders only mirror this map for the recipe book. The output
        // is a lambda because this runs during class init (see registerMeltingRecipe).
        registerMeltingRecipe(
            HumanItemTags.RESIN_BLOCKS,
            () -> HumanPlasticBlocks.DYE_COLOR_TO_PLASTIC.get(DyeColor.GREEN).get().asItem()
        );
    }

    private static void registerMeltingRecipe(Item input, Item output) {
        MELTING_RECIPES.put(input, output);
    }

    /**
     * The output is a supplier because this map is filled from a static initialiser, before the item registry is
     * guaranteed to be ready. A LinkedHashMap keeps the order, which the generated recipe ids follow.
     */
    public static void registerMeltingRecipe(TagKey<Item> input, Supplier<Item> output) {
        MELTING_TAG_RECIPES.put(input, output);
    }

    public IndustrialFurnaceRecipe(
        String group,
        CookingBookCategory cookingBookCategory,
        Ingredient ingredient,
        ItemStack result,
        float experience,
        int cookingTime
    ) {
        super(HumanRecipes.INDUSTRIAL_FURNACE_RECIPE_TYPE.get(), group, cookingBookCategory, ingredient, result, experience, cookingTime);
    }

    /**
     * Creates a recipe from an item if it has a registered melting recipe
     */
    public static IndustrialFurnaceRecipe fromItem(Item input) {
        var output = MELTING_RECIPES.get(input);

        // Item first, then tags, so an exact item entry wins over a tag that contains it.
        if (output == null) {
            output = fromTag(input);
        }

        if (output == null) {
            return null;
        }

        var vanillaTime = 200;
        var processTime = (int) (vanillaTime * SPEED_MULTIPLIER);
        var recipeId = BuiltInRegistries.ITEM.getKey(input).getPath() + "_to_" +
            BuiltInRegistries.ITEM.getKey(output).getPath();

        return new IndustrialFurnaceRecipe(
            recipeId,
            determineRecipeCategory(input),
            Ingredient.of(input),
            new ItemStack(output),
            0.1f, // Default experience
            processTime
        );
    }

    /** Uses the item's {@code builtInRegistryHolder} for tag membership, so a lookup allocates nothing. */
    private static Item fromTag(Item input) {
        var holder = input.builtInRegistryHolder();

        for (var entry : MELTING_TAG_RECIPES.entrySet()) {
            if (holder.is(entry.getKey())) {
                return entry.getValue().get();
            }
        }

        return null;
    }

    private static CookingBookCategory determineRecipeCategory(Item item) {
        return CookingBookCategory.BLOCKS;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return HumanRecipes.INDUSTRIAL_FURNACE_RECIPE_SERIALIZER.get();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }
}
