package com.human.fabric.data.recipe.builder;

import com.human.Human;
import com.human.common.gameplay.recipe.IndustrialFurnaceRecipe;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import static net.minecraft.data.recipes.RecipeProvider.has;

public class IndustrialFurnaceRecipeBuilder implements RecipeBuilder {

    private RecipeCategory category;

    private CookingBookCategory bookCategory;

    private Item result;

    private Ingredient ingredient;

    private float experience;

    private int cookingTime;

    private Map<String, Criterion<?>> criteria = new LinkedHashMap<>();

    @Nullable
    private String group;

    private IndustrialFurnaceRecipeBuilder(
        RecipeCategory recipeCategory,
        CookingBookCategory cookingBookCategory,
        ItemLike itemLike,
        Ingredient ingredient,
        float experience,
        int cookingTime
    ) {
        this.category = recipeCategory;
        this.bookCategory = cookingBookCategory;
        this.result = itemLike.asItem();
        this.ingredient = ingredient;
        this.experience = experience;
        this.cookingTime = cookingTime;
    }

    public static IndustrialFurnaceRecipeBuilder smelting(
        Ingredient ingredient,
        RecipeCategory recipeCategory,
        ItemLike itemLike,
        float experience,
        int cookingTime
    ) {
        return new IndustrialFurnaceRecipeBuilder(
            recipeCategory,
            determineSmeltingRecipeCategory(itemLike),
            itemLike,
            ingredient,
            experience,
            cookingTime
        );
    }

    public IndustrialFurnaceRecipeBuilder withCategory(RecipeCategory category) {
        this.category = category;
        return this;
    }

    public IndustrialFurnaceRecipeBuilder into(ItemLike itemLike) {
        this.result = itemLike.asItem();
        return this;
    }

    public IndustrialFurnaceRecipeBuilder withExperience(float experience) {
        this.experience = experience;
        return this;
    }

    public IndustrialFurnaceRecipeBuilder withCookingTime(int cookingTime) {
        this.cookingTime = cookingTime;
        return this;
    }

    public IndustrialFurnaceRecipeBuilder unlockedBy(String string, Criterion<?> criterion) {
        this.criteria.put(string, criterion);
        return this;
    }

    public IndustrialFurnaceRecipeBuilder group(@Nullable String string) {
        this.group = string;
        return this;
    }

    public Item getResult() {
        return this.result;
    }

    public void save(RecipeOutput recipeOutput, ResourceLocation resourceLocation) {
        this.ensureValid(resourceLocation);
        Advancement.Builder builder = recipeOutput.advancement()
            .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(resourceLocation))
            .rewards(AdvancementRewards.Builder.recipe(resourceLocation))
            .requirements(AdvancementRequirements.Strategy.OR);
        this.criteria.forEach(builder::addCriterion);
        IndustrialFurnaceRecipe recipe = new IndustrialFurnaceRecipe(
            Objects.requireNonNullElse(this.group, ""),
            this.bookCategory,
            this.ingredient,
            new ItemStack(this.result),
            this.experience,
            this.cookingTime
        );
        recipeOutput.accept(
            resourceLocation,
            recipe,
            builder.build(resourceLocation.withPrefix("recipes/" + this.category.getFolderName() + "/"))
        );
    }

    public void saveWithSuffix(RecipeOutput recipeOutput, String suffix) {
        ResourceLocation resourceLocation = ResourceLocation.fromNamespaceAndPath(
            Human.MOD_ID,
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(this.result).getPath() + "_from_" +
                ingredient.getItems()[0].getDescriptionId() + suffix
        );

        this.save(recipeOutput, resourceLocation);
    }

    private static CookingBookCategory determineSmeltingRecipeCategory(ItemLike itemLike) {
        if (itemLike.asItem().components().has(DataComponents.FOOD)) {
            return CookingBookCategory.FOOD;
        } else {
            return itemLike.asItem() instanceof BlockItem ? CookingBookCategory.BLOCKS : CookingBookCategory.MISC;
        }
    }

    private void ensureValid(ResourceLocation resourceLocation) {
        if (this.criteria.isEmpty()) {
            throw new IllegalStateException("No way of obtaining recipe " + resourceLocation);
        }
    }

    public static void ensureRegistration(RecipeOutput recipeOutput) {
        for (var entry : IndustrialFurnaceRecipe.MELTING_RECIPES.entrySet()) {
            var input = entry.getKey();
            var output = entry.getValue();

            var recipeId = ResourceLocation.fromNamespaceAndPath(
                Human.MOD_ID,
                BuiltInRegistries.ITEM.getKey(output).getPath() +
                    "_from_" +
                    BuiltInRegistries.ITEM.getKey(input).getPath() +
                    "_industrial_furnace"
            );

            emit(recipeOutput, recipeId, Ingredient.of(input), output, has(input));
        }

        // Tag recipes need their own loop: the one above builds ids and unlock criteria from the input's item key,
        // which a tag doesn't have, so tag melts would work in the furnace but show in no recipe book or JEI.
        for (var entry : IndustrialFurnaceRecipe.MELTING_TAG_RECIPES.entrySet()) {
            var tag = entry.getKey();
            // .get() is safe here: datagen runs long after registration. The map stores a supplier because it is
            // filled in a static initialiser.
            var output = entry.getValue().get();

            var recipeId = ResourceLocation.fromNamespaceAndPath(
                Human.MOD_ID,
                BuiltInRegistries.ITEM.getKey(output).getPath() +
                    "_from_" +
                    tag.location().getPath() +
                    "_industrial_furnace"
            );

            // Unlocks on the result, not the input: the tag's members come from an optional sibling mod, so has(tag)
            // could never be met without it.
            emit(recipeOutput, recipeId, Ingredient.of(tag), output, has(output));
        }
    }

    private static void emit(
        RecipeOutput recipeOutput,
        ResourceLocation recipeId,
        Ingredient ingredient,
        Item output,
        Criterion<InventoryChangeTrigger.TriggerInstance> criterion
    ) {
        emit(recipeOutput, recipeId, ingredient, output, criterion, 0.1f, 100);
    }

    /** The usual "has the input item" unlock, for melts written outside this class. */
    public static Criterion<InventoryChangeTrigger.TriggerInstance> unlockedByHaving(ItemLike item) {
        return has(item);
    }

    /** One melt with its own experience and cooking time (the IndustrialFurnaceRecipeProvider extras). */
    public static void emit(
        RecipeOutput recipeOutput,
        ResourceLocation recipeId,
        Ingredient ingredient,
        Item output,
        Criterion<InventoryChangeTrigger.TriggerInstance> criterion,
        float experience,
        int cookingTime
    ) {
        var recipe = new IndustrialFurnaceRecipe(
            "",
            CookingBookCategory.BLOCKS,
            ingredient,
            new ItemStack(output),
            experience,
            cookingTime
        );

        var advancementBuilder = recipeOutput.advancement()
            .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(recipeId))
            .rewards(AdvancementRewards.Builder.recipe(recipeId))
            .requirements(AdvancementRequirements.Strategy.OR);

        advancementBuilder.addCriterion("has_item", criterion);

        recipeOutput.accept(
            recipeId,
            recipe,
            advancementBuilder.build(recipeId.withPrefix("recipes/building_blocks/"))
        );
    }
}
