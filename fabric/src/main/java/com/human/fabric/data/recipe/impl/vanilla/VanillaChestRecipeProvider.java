package com.human.fabric.data.recipe.impl.vanilla;

import com.blib.fabric.data.recipe.builder.RecipeBuilder;
import com.human.common.registry.init.item.HumanBlockItems;
import com.human.compatibility.HumanCommonItemTags;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.world.item.Items;

public class VanillaChestRecipeProvider {

    public static void provide(RecipeBuilder builder) {
        createChestRecipes(builder);
    }

    private static void createChestRecipes(RecipeBuilder builder) {
        builder.shaped()
            .withCategory(RecipeCategory.DECORATIONS)
            .define('#', HumanCommonItemTags.INGOTS_LEAD)
            .define('C', Items.CHEST)
            .pattern("###")
            .pattern("#C#")
            .pattern("###")
            .into(1, HumanBlockItems.LEAD_CHEST);

        // [stated] Nov 13 - the ammo chest shared the steel framed crate's recipe (eight steel round a chest), so it
        // now
        // takes aluminum ingots in the four corners.
        builder.shaped()
            .withCategory(RecipeCategory.DECORATIONS)
            .define('#', HumanCommonItemTags.INGOTS_STEEL)
            .define('A', HumanCommonItemTags.INGOTS_ALUMINUM)
            .define('C', Items.CHEST)
            .pattern("A#A")
            .pattern("#C#")
            .pattern("A#A")
            .into(1, HumanBlockItems.AMMO_CHEST);
    }
}
