package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.recipe.GunUnloadRecipe;
import com.human.common.gameplay.recipe.IndustrialFurnaceRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCookingSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import org.jetbrains.annotations.NotNull;

public class HumanRecipes {

    private static final BLibRegistry<RecipeSerializer<?>> SERIALIZER_REGISTRY = Human.MOD.registries()
        .create(
            BuiltInRegistries.RECIPE_SERIALIZER
        );

    private static final BLibRegistry<RecipeType<?>> TYPE_REGISTRY = Human.MOD.registries().create(BuiltInRegistries.RECIPE_TYPE);

    public static final BLibHolder<? extends RecipeSerializer<IndustrialFurnaceRecipe>> INDUSTRIAL_FURNACE_RECIPE_SERIALIZER =
        create(
            "industrial_furnace",
            IndustrialFurnaceRecipe::new,
            100
        );

    /** Empties any gun placed alone in a crafting grid, keeping every other component. See {@link GunUnloadRecipe}. */
    public static final BLibHolder<SimpleCraftingRecipeSerializer<GunUnloadRecipe>> GUN_UNLOAD_RECIPE_SERIALIZER =
        SERIALIZER_REGISTRY.createHolder(
            "gun_unload",
            () -> new SimpleCraftingRecipeSerializer<>(GunUnloadRecipe::new)
        );

    private static @NotNull <T extends AbstractCookingRecipe> BLibHolder<SimpleCookingSerializer<T>> create(
        String path,
        AbstractCookingRecipe.Factory<T> factory,
        int cookingTime
    ) {
        return SERIALIZER_REGISTRY.createHolder(
            path,
            () -> new SimpleCookingSerializer<>(factory, cookingTime)
        );
    }

    public static final BLibHolder<RecipeType<IndustrialFurnaceRecipe>> INDUSTRIAL_FURNACE_RECIPE_TYPE = create(
        "industrial_furnace"
    );

    /** The electric grinder's recipes - see {@link com.human.common.gameplay.recipe.GrinderRecipe}. */
    public static final BLibHolder<RecipeType<com.human.common.gameplay.recipe.GrinderRecipe>> GRINDING_TYPE = create("grinding");

    public static final BLibHolder<RecipeSerializer<com.human.common.gameplay.recipe.GrinderRecipe>> GRINDING_SERIALIZER =
        SERIALIZER_REGISTRY.createHolder("grinding", com.human.common.gameplay.recipe.GrinderRecipe.Serializer::new);

    /** The electric press's recipes - see {@link com.human.common.gameplay.recipe.PressRecipe}. */
    public static final BLibHolder<RecipeType<com.human.common.gameplay.recipe.PressRecipe>> PRESSING_TYPE = create("pressing");

    public static final BLibHolder<RecipeSerializer<com.human.common.gameplay.recipe.PressRecipe>> PRESSING_SERIALIZER =
        SERIALIZER_REGISTRY.createHolder("pressing", com.human.common.gameplay.recipe.PressRecipe.Serializer::new);

    /** The electric hydrator's recipes - see {@link com.human.common.gameplay.recipe.HydratorRecipe}. */
    public static final BLibHolder<RecipeType<com.human.common.gameplay.recipe.HydratorRecipe>> HYDRATING_TYPE = create("hydrating");

    public static final BLibHolder<RecipeSerializer<com.human.common.gameplay.recipe.HydratorRecipe>> HYDRATING_SERIALIZER =
        SERIALIZER_REGISTRY.createHolder("hydrating", com.human.common.gameplay.recipe.HydratorRecipe.Serializer::new);

    /** The electric freezer's recipes - see {@link com.human.common.gameplay.recipe.FreezerRecipe}. */
    public static final BLibHolder<RecipeType<com.human.common.gameplay.recipe.FreezerRecipe>> FREEZING_TYPE = create("freezing");

    public static final BLibHolder<RecipeSerializer<com.human.common.gameplay.recipe.FreezerRecipe>> FREEZING_SERIALIZER =
        SERIALIZER_REGISTRY.createHolder("freezing", com.human.common.gameplay.recipe.FreezerRecipe.Serializer::new);

    /**
     * [stated] Nov 12 - the Uranium Processor's recipes, see
     * {@link com.human.common.gameplay.recipe.UraniumProcessingRecipe}. Other mods' {@code c:dusts/uranium} needs no
     * recipe here (their own smelting decides).
     */
    public static final BLibHolder<RecipeType<com.human.common.gameplay.recipe.UraniumProcessingRecipe>> URANIUM_PROCESSING_TYPE =
        create("uranium_processing");

    public static final BLibHolder<RecipeSerializer<com.human.common.gameplay.recipe.UraniumProcessingRecipe>> URANIUM_PROCESSING_SERIALIZER =
        SERIALIZER_REGISTRY.createHolder(
            "uranium_processing",
            com.human.common.gameplay.recipe.UraniumProcessingRecipe.Serializer::new
        );

    /**
     * [stated] Nov 13 - not a real recipe: carries the harvest products table to clients for the recipe viewers (see
     * {@link com.human.common.gameplay.harvest.HarvestTableRecipe}).
     */
    public static final BLibHolder<RecipeType<com.human.common.gameplay.harvest.HarvestTableRecipe>> HARVEST_TABLE_TYPE = create(
        "harvest_table"
    );

    public static final BLibHolder<RecipeSerializer<com.human.common.gameplay.harvest.HarvestTableRecipe>> HARVEST_TABLE_SERIALIZER =
        SERIALIZER_REGISTRY.createHolder("harvest_table", com.human.common.gameplay.harvest.HarvestTableRecipe.Serializer::new);

    private static @NotNull <T extends Recipe<?>> BLibHolder<RecipeType<T>> create(String path) {
        return TYPE_REGISTRY.createHolder(path, () -> new RecipeType<>() {

            @Override
            public String toString() {
                return path;
            }
        });
    }

    private HumanRecipes() {}

    public static void initialize() {
        SERIALIZER_REGISTRY.registerAll();
        TYPE_REGISTRY.registerAll();
    }
}
