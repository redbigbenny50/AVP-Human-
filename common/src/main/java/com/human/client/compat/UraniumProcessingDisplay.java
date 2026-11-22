package com.human.client.compat;

import com.human.common.gameplay.recipe.UraniumDustSmelting;
import com.human.common.gameplay.recipe.UraniumProcessingRecipe;
import com.human.common.registry.init.HumanRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.List;

/**
 * One Uranium Processor conversion, for the recipe viewers ([stated] Nov 12 - every new machine ships with its JEI, REI
 * and EMI support). Built from the SAME two sources the machine uses, so a viewer can never show a conversion the
 * machine does not do, or miss one it does:
 * <ul>
 * <li>every {@code avp_human:uranium_processing} recipe - {@code chambers} of the input make the result (autunite: four
 * chambers, one ingot);</li>
 * <li>every other mod's {@code c:dusts/uranium} with a smelting recipe - one per chamber, so a full run shows all four
 * chambers and four times that mod's smelting result ({@link UraniumDustSmelting}).</li>
 * </ul>
 */
public record UraniumProcessingDisplay(
    Ingredient input,
    int chambers,
    ItemStack output,
    int time
) {

    public static List<UraniumProcessingDisplay> all(RecipeManager recipeManager, RegistryAccess registryAccess) {
        var displays = new ArrayList<UraniumProcessingDisplay>();

        for (var holder : recipeManager.getAllRecipesFor(HumanRecipes.URANIUM_PROCESSING_TYPE.get())) {
            var recipe = holder.value();
            displays.add(
                new UraniumProcessingDisplay(recipe.getIngredient(), recipe.getChambers(), recipe.getResult().copy(), recipe.getTime())
            );
        }

        for (var dust : UraniumDustSmelting.all(recipeManager, registryAccess).entrySet()) {
            var dustStack = new ItemStack(dust.getKey());
            var covered = displays.stream().anyMatch(display -> display.input().test(dustStack));

            // A dust with its own processing recipe is made by that recipe, exactly as the machine checks recipes
            // first.
            if (!covered) {
                var perRun = dust.getValue().copyWithCount(dust.getValue().getCount() * UraniumProcessingRecipe.CHAMBERS);
                displays.add(
                    new UraniumProcessingDisplay(
                        Ingredient.of(dust.getKey()),
                        UraniumProcessingRecipe.CHAMBERS,
                        perRun,
                        UraniumProcessingRecipe.DEFAULT_TIME
                    )
                );
            }
        }

        return displays;
    }
}
