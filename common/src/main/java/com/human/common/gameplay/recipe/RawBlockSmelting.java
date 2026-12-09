package com.human.common.gameplay.recipe;

import com.human.Human;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Industrial Furnace bulk smelting: a raw ore storage block cooks straight into its metal block, for any mod's ore,
 * only when the 9:9 ratio holds - the {@code c:storage_blocks/raw_<metal>} input unpacks into exactly 9, and the
 * {@code c:storage_blocks/<metal>} output crafts from exactly nine {@code c:ingots/<metal>}. It costs
 * {@link #FUEL_MULTIPLIER} items' worth of fuel or power. Computed from the live recipe manager (other mods' tags and
 * recipes are only known once loaded) and cached; a data reload rebuilds it.
 */
public final class RawBlockSmelting {

    /** Fuel or power cost of one raw block, in items' worth: eight, though it yields nine ingots' worth. */
    public static final int FUEL_MULTIPLIER = 8;

    /** Same cook time as every other Industrial Furnace recipe. */
    private static final int COOK_TIME = 100;

    private static final String ID_PREFIX = "raw_block_smelting/";

    /**
     * Per recipe manager, plus the recipe collection it was built from: the client keeps one manager for the session
     * and swaps its recipes on join and reload, so the table is rebuilt when the collection object changes.
     */
    private static final Map<RecipeManager, Entry> CACHE = new WeakHashMap<>();

    private record Entry(
        Object source,
        Map<Item, RecipeHolder<IndustrialFurnaceRecipe>> table
    ) {}

    private RawBlockSmelting() {}

    /** The conversion for this input, if it is a raw block that passes the 9:9 rule. Cheap: a cached map lookup. */
    public static Optional<RecipeHolder<IndustrialFurnaceRecipe>> find(Level level, ItemStack input) {
        // Only the server cooks. The client never builds a table here, so it cannot cache one before its tags arrive.
        if (level == null || level.isClientSide || input.isEmpty()) {
            return Optional.empty();
        }
        return Optional.ofNullable(table(level.getRecipeManager(), level.registryAccess()).get(input.getItem()));
    }

    /** Every conversion, for the recipe viewers. */
    public static List<RecipeHolder<IndustrialFurnaceRecipe>> all(RecipeManager recipeManager, RegistryAccess registryAccess) {
        return List.copyOf(table(recipeManager, registryAccess).values());
    }

    /** Whether a recipe holder is one of these conversions (so the furnace charges 8 items' worth of fuel). */
    public static boolean isRawBlockRecipe(RecipeHolder<?> holder) {
        return holder != null
            && Human.MOD_ID.equals(holder.id().getNamespace())
            && holder.id().getPath().startsWith(ID_PREFIX);
    }

    private static synchronized Map<Item, RecipeHolder<IndustrialFurnaceRecipe>> table(
        RecipeManager recipeManager,
        RegistryAccess registryAccess
    ) {
        Object source = recipeManager.getRecipes();
        Entry entry = CACHE.get(recipeManager);
        if (entry == null || entry.source() != source) {
            entry = new Entry(source, build(recipeManager, registryAccess));
            CACHE.put(recipeManager, entry);
        }
        return entry.table();
    }

    private static Map<Item, RecipeHolder<IndustrialFurnaceRecipe>> build(RecipeManager recipeManager, RegistryAccess registryAccess) {
        // One pass over the crafting recipes: the "unpack into 9" recipes and the "9 ingredients into 1" recipes.
        List<Recipe<?>> unpackRecipes = new ArrayList<>();
        Map<Item, List<Recipe<?>>> packRecipesByResult = new HashMap<>();
        for (RecipeHolder<?> holder : recipeManager.getRecipes()) {
            Recipe<?> recipe = holder.value();
            if (recipe.getType() != RecipeType.CRAFTING) {
                continue;
            }
            ItemStack result;
            try {
                result = recipe.getResultItem(registryAccess);
            } catch (Exception ignored) {
                continue; // a special recipe with no fixed result
            }
            if (result.isEmpty()) {
                continue;
            }
            int ingredients = 0;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (!ingredient.isEmpty()) {
                    ingredients++;
                }
            }
            if (ingredients == 1 && result.getCount() == 9) {
                unpackRecipes.add(recipe);
            } else if (ingredients == 9 && result.getCount() == 1) {
                packRecipesByResult.computeIfAbsent(result.getItem(), item -> new ArrayList<>()).add(recipe);
            }
        }

        Map<Item, RecipeHolder<IndustrialFurnaceRecipe>> table = new LinkedHashMap<>();
        BuiltInRegistries.ITEM.getTags()
            .filter(pair -> isRawStorageTag(pair.getFirst()))
            .sorted(Comparator.comparing(pair -> pair.getFirst().location().toString()))
            .forEach(pair -> {
                String metal = pair.getFirst().location().getPath().substring("storage_blocks/raw_".length());
                Optional<Item> block = metalBlockFor(metal, packRecipesByResult);
                if (block.isEmpty()) {
                    return;
                }
                for (Holder<Item> rawHolder : pair.getSecond()) {
                    Item raw = rawHolder.value();
                    if (
                        !(raw instanceof BlockItem) || raw == block.get() || table.containsKey(raw) || !unpacksIntoNine(raw, unpackRecipes)
                    ) {
                        continue;
                    }
                    table.put(raw, holder(raw, block.get()));
                }
            });
        return table;
    }

    private static boolean isRawStorageTag(TagKey<Item> tag) {
        return "c".equals(tag.location().getNamespace()) && tag.location().getPath().startsWith("storage_blocks/raw_");
    }

    /** The metal block for this metal that genuinely crafts from nine of its ingots, preferring vanilla's own. */
    private static Optional<Item> metalBlockFor(String metal, Map<Item, List<Recipe<?>>> packRecipesByResult) {
        Optional<HolderSet.Named<Item>> blocks = BuiltInRegistries.ITEM.getTag(itemTag("storage_blocks/" + metal));
        Optional<HolderSet.Named<Item>> ingots = BuiltInRegistries.ITEM.getTag(itemTag("ingots/" + metal));
        if (blocks.isEmpty() || ingots.isEmpty() || ingots.get().size() == 0) {
            return Optional.empty();
        }
        List<ItemStack> ingotStacks = new ArrayList<>();
        for (Holder<Item> ingot : ingots.get()) {
            ingotStacks.add(new ItemStack(ingot.value()));
        }
        List<Item> candidates = new ArrayList<>();
        for (Holder<Item> blockHolder : blocks.get()) {
            Item block = blockHolder.value();
            if (block instanceof BlockItem && craftsFromNineIngots(packRecipesByResult.get(block), ingotStacks)) {
                candidates.add(block);
            }
        }
        // Deterministic when two mods both provide, say, a tin block: vanilla first, then by registry id.
        candidates.sort(
            Comparator
                .comparing((Item item) -> !"minecraft".equals(BuiltInRegistries.ITEM.getKey(item).getNamespace()))
                .thenComparing(item -> BuiltInRegistries.ITEM.getKey(item).toString())
        );
        return candidates.stream().findFirst();
    }

    private static boolean craftsFromNineIngots(List<Recipe<?>> recipes, List<ItemStack> ingots) {
        if (recipes == null) {
            return false;
        }
        for (Recipe<?> recipe : recipes) {
            boolean allIngots = true;
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) {
                    continue;
                }
                boolean accepts = false;
                for (ItemStack ingot : ingots) {
                    if (ingredient.test(ingot)) {
                        accepts = true;
                        break;
                    }
                }
                if (!accepts) {
                    allIngots = false;
                    break;
                }
            }
            if (allIngots) {
                return true;
            }
        }
        return false;
    }

    private static boolean unpacksIntoNine(Item raw, List<Recipe<?>> unpackRecipes) {
        ItemStack stack = new ItemStack(raw);
        for (Recipe<?> recipe : unpackRecipes) {
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (!ingredient.isEmpty() && ingredient.test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static RecipeHolder<IndustrialFurnaceRecipe> holder(Item raw, Item block) {
        ResourceLocation rawId = BuiltInRegistries.ITEM.getKey(raw);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(
            Human.MOD_ID,
            ID_PREFIX + rawId.getNamespace() + "/" + rawId.getPath()
        );
        IndustrialFurnaceRecipe recipe = new IndustrialFurnaceRecipe(
            "raw_block_smelting",
            CookingBookCategory.BLOCKS,
            Ingredient.of(raw),
            new ItemStack(block),
            0.9F,
            COOK_TIME
        );
        return new RecipeHolder<>(id, recipe);
    }

    private static TagKey<Item> itemTag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
