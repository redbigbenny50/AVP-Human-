package com.human.common.gameplay.recipe;

import com.human.common.registry.init.HumanRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * A Uranium Processor recipe ([stated] Nov 12): the four lead chambers spin, heat and pressurise ONE item each per run.
 * {@code chambers} is how many chambers of this item make one {@code result} - our autunite takes all four for one
 * uranium ingot, real-world style (a lot of ore for a little metal).
 * <h2>DATA, NOT CODE</h2> Every recipe is a JSON file under {@code data/<namespace>/recipe/}:
 *
 * <pre>
 * { "type": "avp_human:uranium_processing",
 *   "ingredient": { "tag": "c:dusts/autunite" },
 *   "chambers": 4,
 *   "result": { "id": "avp_human:uranium_ingot", "count": 1 },
 *   "time": 200 }
 * </pre>
 *
 * {@code chambers} (1-4, default 4) and {@code time} (ticks, default 200) are optional. A run with eight chambers'
 * worth is never possible - there are four - so a 2-chamber recipe makes two results when all four chambers hold it.
 * <h2>OTHER MODS' URANIUM DUST NEEDS NO FILE</h2> Anything tagged {@code c:dusts/uranium} without a recipe here makes,
 * per chamber, whatever that mod's own smelting makes from one dust - see {@link UraniumDustSmelting}.
 */
public class UraniumProcessingRecipe implements Recipe<SingleRecipeInput> {

    public static final int CHAMBERS = 4;

    public static final int DEFAULT_TIME = 200;

    private final Ingredient ingredient;

    private final int chambers;

    private final ItemStack result;

    private final int time;

    public UraniumProcessingRecipe(Ingredient ingredient, int chambers, ItemStack result, int time) {
        this.ingredient = ingredient;
        this.chambers = Math.max(1, Math.min(CHAMBERS, chambers));
        this.result = result;
        this.time = Math.max(1, time);
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    /** How many chambers of this item make one result (1-4). */
    public int getChambers() {
        return chambers;
    }

    public ItemStack getResult() {
        return result;
    }

    public int getTime() {
        return time;
    }

    @Override
    public boolean matches(@NotNull SingleRecipeInput input, @NotNull Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull SingleRecipeInput input, HolderLookup.@NotNull Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return result;
    }

    /** ⚠ Keeps vanilla's recipe book out of it - otherwise the client logs "unknown recipe category" for each. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return HumanRecipes.URANIUM_PROCESSING_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return HumanRecipes.URANIUM_PROCESSING_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<UraniumProcessingRecipe> {

        private static final MapCodec<UraniumProcessingRecipe> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(UraniumProcessingRecipe::getIngredient),
                Codec.INT.optionalFieldOf("chambers", CHAMBERS).forGetter(UraniumProcessingRecipe::getChambers),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(UraniumProcessingRecipe::getResult),
                Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(UraniumProcessingRecipe::getTime)
            ).apply(instance, UraniumProcessingRecipe::new)
        );

        private static final StreamCodec<RegistryFriendlyByteBuf, UraniumProcessingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC,
            UraniumProcessingRecipe::getIngredient,
            ByteBufCodecs.VAR_INT,
            UraniumProcessingRecipe::getChambers,
            ItemStack.STREAM_CODEC,
            UraniumProcessingRecipe::getResult,
            ByteBufCodecs.VAR_INT,
            UraniumProcessingRecipe::getTime,
            UraniumProcessingRecipe::new
        );

        @Override
        public @NotNull MapCodec<UraniumProcessingRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, UraniumProcessingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
