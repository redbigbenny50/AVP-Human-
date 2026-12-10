package com.human.fabric.data.recipe.impl;

import com.human.common.registry.init.block.CoreBlocks;
import com.human.common.registry.init.block.HumanIndustrialGlassBlocks;
import com.human.fabric.data.recipe.builder.IndustrialFurnaceRecipeBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * The Industrial Furnace melts that are not in {@code IndustrialFurnaceRecipe.MELTING_RECIPES} (whose recipes
 * {@code IndustrialFurnaceRecipeBuilder.ensureRegistration} writes): any glass back to industrial glass, and latex to
 * rubber. Before, this provider was never called and its builders were never saved, so these 34 recipes existed only as
 * old leftover files that a clean datagen run would have deleted. Same ids as those files.
 */
public final class IndustrialFurnaceRecipeProvider {

    private IndustrialFurnaceRecipeProvider() {}

    public static void provide(RecipeOutput output) {
        var industrialGlass = HumanIndustrialGlassBlocks.INDUSTRIAL_GLASS.get().asItem();

        melt(output, Items.GLASS, industrialGlass, 0.1F, 100);

        for (var dyeColor : DyeColor.values()) {
            melt(
                output,
                BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(dyeColor.getName() + "_stained_glass")),
                industrialGlass,
                0.1F,
                100
            );
            melt(
                output,
                HumanIndustrialGlassBlocks.DYE_COLOR_TO_INDUSTRIAL_GLASS.get(dyeColor).get().asItem(),
                industrialGlass,
                0.1F,
                100
            );
        }

        // Latex -> Rubber. Only the industrial furnace does it, which makes it worth building before the power tree.
        melt(output, CoreBlocks.LATEX_BLOCK.get().asItem(), CoreBlocks.RUBBER_BLOCK.get().asItem(), 0.3F, 200);
    }

    private static void melt(RecipeOutput output, Item input, Item result, float experience, int cookingTime) {
        var id = ResourceLocation.fromNamespaceAndPath(
            "avp_human",
            BuiltInRegistries.ITEM.getKey(result).getPath() + "_from_" + BuiltInRegistries.ITEM.getKey(input).getPath()
                + "_industrial_furnace"
        );

        IndustrialFurnaceRecipeBuilder.emit(
            output,
            id,
            Ingredient.of(input),
            result,
            IndustrialFurnaceRecipeBuilder.unlockedByHaving(input),
            experience,
            cookingTime
        );
    }
}
