package com.human.common.gameplay.recipe;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Other mods' uranium dust in the Uranium Processor ([stated] Nov 12): "if say oritech or mekanism needs 1 uranium dust
 * to make an ingot then the 4 slots would make 4 ingots". So anything tagged {@code c:dusts/uranium} makes, per
 * chamber, exactly what that mod's own furnace recipe makes from one dust - read from the live smelting recipes, never
 * assumed, so it always matches whatever the other mod does.
 * <p>
 * A dust with an {@code avp_human:uranium_processing} recipe uses that recipe instead (the machine logic checks recipes
 * first); a dust with no smelting recipe is simply not accepted.
 * </p>
 * <h2>COST</h2> Worked out once per recipe manager and cached; a reload or a new server builds a fresh table. The table
 * is keyed on the manager AND the recipe collection it hands out, because the client keeps one manager for the whole
 * session and swaps its recipes on every join and reload.
 */
public final class UraniumDustSmelting {

    public static final TagKey<Item> URANIUM_DUSTS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("c", "dusts/uranium")
    );

    private record Entry(
        Object source,
        Map<Item, ItemStack> table
    ) {}

    private static final Map<RecipeManager, Entry> CACHE = new WeakHashMap<>();

    private UraniumDustSmelting() {}

    /** What one chamber of this dust makes, or EMPTY when it is not another mod's smeltable uranium dust. */
    public static ItemStack resultFor(Level level, ItemStack dust) {
        if (level == null || dust.isEmpty()) {
            return ItemStack.EMPTY;
        }

        var result = table(level.getRecipeManager(), level.registryAccess()).get(dust.getItem());

        return result == null ? ItemStack.EMPTY : result.copy();
    }

    /** Every dust this rule covers and what one chamber of it makes, for the recipe viewers. */
    public static Map<Item, ItemStack> all(RecipeManager recipeManager, RegistryAccess registryAccess) {
        return Map.copyOf(table(recipeManager, registryAccess));
    }

    private static synchronized Map<Item, ItemStack> table(RecipeManager recipeManager, RegistryAccess registryAccess) {
        Object source = recipeManager.getRecipes();
        var entry = CACHE.get(recipeManager);

        if (entry == null || entry.source() != source) {
            entry = new Entry(source, build(recipeManager, registryAccess));
            CACHE.put(recipeManager, entry);
        }

        return entry.table();
    }

    private static Map<Item, ItemStack> build(RecipeManager recipeManager, RegistryAccess registryAccess) {
        var table = new LinkedHashMap<Item, ItemStack>();
        var dusts = BuiltInRegistries.ITEM.getTag(URANIUM_DUSTS);

        if (dusts.isEmpty()) {
            return table;
        }

        for (Holder<Item> holder : dusts.get()) {
            var dust = new ItemStack(holder.value());

            for (RecipeHolder<?> recipe : recipeManager.getAllRecipesFor(RecipeType.SMELTING)) {
                var smelting = recipe.value();

                if (smelting.getIngredients().isEmpty() || !smelting.getIngredients().get(0).test(dust)) {
                    continue;
                }

                var result = smelting.getResultItem(registryAccess);

                if (!result.isEmpty()) {
                    table.put(holder.value(), result.copy());
                    break;
                }
            }
        }

        return table;
    }
}
