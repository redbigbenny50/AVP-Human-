package com.human.common.gameplay.geologist;

import com.human.common.registry.init.HumanGeologist;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * One Geology Table job ([stated] Nov 17). The table picks its job from what goes in:
 * <ul>
 * <li><b>assay</b> - an ore block. Its MAIN output is the ore's own loot table rolled as if mined with a Fortune III
 * pickaxe, never fewer than two of its main drop ([stated] Nov 17, "Fortune III roll, min 2"), so any mod's ore works
 * without being listed. On top of that ONE roll picks at most one impurity from {@code results}: their chances add up,
 * so 12% + 8% + 6% + 1% + 0.5% means a 27.5% chance of some impurity and 72.5% of none. Impurity counts lean low.</li>
 * <li><b>sieve</b> - gravel and sand. Every result rolls on its own; the input is used up.</li>
 * <li><b>crack</b> - a geode. Every result rolls on its own.</li>
 * </ul>
 * <h2>DATA, NOT CODE</h2> Every recipe is a JSON file, so pack makers can add their own:
 *
 * <pre>
 * { "type": "avp_human:geology",
 *   "kind": "assay",
 *   "ingredient": { "tag": "c:ores/iron" },
 *   "results": [ { "result": { "id": "minecraft:raw_copper" }, "chance": 0.12, "min": 1, "max": 3 } ],
 *   "time": 200,
 *   "priority": 0 }
 * </pre>
 *
 * A result's {@code chance} defaults to 1, {@code min}/{@code max} to the stack's own count. {@code priority} picks
 * between two recipes that both take an item: the ore-specific lists sit at 0, the catch-all list for every other
 * {@code #c:ores} at -1.
 */
public class GeologyRecipe implements Recipe<SingleRecipeInput> {

    public static final int DEFAULT_TIME = 200;

    public static final String ASSAY = "assay";

    public static final String SIEVE = "sieve";

    public static final String CRACK = "crack";

    /** One possible output: the item, its chance (0-1), and how many (min-max, leaning low for impurities). */
    public record Result(
        ItemStack stack,
        float chance,
        int min,
        int max
    ) {

        public static final Codec<Result> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(Result::stack),
                Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(Result::chance),
                Codec.INT.optionalFieldOf("min", 0).forGetter(Result::min),
                Codec.INT.optionalFieldOf("max", 0).forGetter(Result::max)
            ).apply(instance, Result::new)
        );

        public static final StreamCodec<RegistryFriendlyByteBuf, Result> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC,
            Result::stack,
            ByteBufCodecs.FLOAT,
            Result::chance,
            ByteBufCodecs.VAR_INT,
            Result::min,
            ByteBufCodecs.VAR_INT,
            Result::max,
            Result::new
        );

        /** The fewest that can come out (the stack's own count when {@code min} is not given). */
        public int lowest() {
            return min > 0 ? min : Math.max(1, stack.getCount());
        }

        /** The most that can come out. */
        public int highest() {
            return Math.max(lowest(), max > 0 ? max : stack.getCount());
        }

        /**
         * How many this time. Leaning low ([stated] Nov 17: "the amount can vary between 1-5", rare finds rare): the
         * square of a uniform roll, so of 1-5 about 45% are 1, 18% 2, 14% 3, 12% 4 and 11% 5.
         */
        public int rollCount(RandomSource random) {
            var span = highest() - lowest() + 1;
            if (span <= 1) {
                return lowest();
            }
            var r = random.nextFloat();
            return lowest() + Math.min(span - 1, (int) (r * r * span));
        }

        public ItemStack rolled(RandomSource random) {
            return stack.copyWithCount(rollCount(random));
        }
    }

    private final String kind;

    private final Ingredient ingredient;

    private final List<Result> results;

    private final int time;

    private final int priority;

    public GeologyRecipe(String kind, Ingredient ingredient, List<Result> results, int time, int priority) {
        this.kind = normaliseKind(kind);
        this.ingredient = ingredient;
        this.results = List.copyOf(results);
        this.time = Math.max(1, time);
        this.priority = priority;
    }

    private static String normaliseKind(String kind) {
        if (SIEVE.equals(kind) || CRACK.equals(kind)) {
            return kind;
        }
        return ASSAY;
    }

    public String getKind() {
        return kind;
    }

    public boolean isAssay() {
        return ASSAY.equals(kind);
    }

    public Ingredient getIngredient() {
        return ingredient;
    }

    public List<Result> getResults() {
        return results;
    }

    public int getTime() {
        return time;
    }

    public int getPriority() {
        return priority;
    }

    /**
     * The extra outputs of one job. An assay makes ONE roll against all its impurities (their chances added); a sieve
     * or a crack rolls each result on its own.
     */
    public List<ItemStack> rollExtras(RandomSource random) {
        var out = new ArrayList<ItemStack>();

        if (isAssay()) {
            var roll = random.nextFloat();
            var running = 0.0F;
            for (var result : results) {
                running += result.chance();
                if (roll < running) {
                    out.add(result.rolled(random));
                    break;
                }
            }
            return out;
        }

        for (var result : results) {
            if (result.chance() >= 1.0F || random.nextFloat() < result.chance()) {
                out.add(result.rolled(random));
            }
        }

        return out;
    }

    @Override
    public boolean matches(@NotNull SingleRecipeInput input, @NotNull Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull SingleRecipeInput input, HolderLookup.@NotNull Provider registries) {
        return results.isEmpty() ? ItemStack.EMPTY : results.get(0).stack().copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return results.isEmpty() ? ItemStack.EMPTY : results.get(0).stack();
    }

    /** ⚠ Keeps vanilla's recipe book out of it - otherwise the client logs "unknown recipe category" for each. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return HumanGeologist.GEOLOGY_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return HumanGeologist.GEOLOGY_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<GeologyRecipe> {

        private static final MapCodec<GeologyRecipe> CODEC = RecordCodecBuilder.mapCodec(
            instance -> instance.group(
                Codec.STRING.optionalFieldOf("kind", ASSAY).forGetter(GeologyRecipe::getKind),
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(GeologyRecipe::getIngredient),
                Result.CODEC.listOf().optionalFieldOf("results", List.of()).forGetter(GeologyRecipe::getResults),
                Codec.INT.optionalFieldOf("time", DEFAULT_TIME).forGetter(GeologyRecipe::getTime),
                Codec.INT.optionalFieldOf("priority", 0).forGetter(GeologyRecipe::getPriority)
            ).apply(instance, GeologyRecipe::new)
        );

        private static final StreamCodec<RegistryFriendlyByteBuf, GeologyRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8,
            GeologyRecipe::getKind,
            Ingredient.CONTENTS_STREAM_CODEC,
            GeologyRecipe::getIngredient,
            Result.STREAM_CODEC.apply(ByteBufCodecs.list()),
            GeologyRecipe::getResults,
            ByteBufCodecs.VAR_INT,
            GeologyRecipe::getTime,
            ByteBufCodecs.INT,
            GeologyRecipe::getPriority,
            GeologyRecipe::new
        );

        @Override
        public @NotNull MapCodec<GeologyRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, GeologyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
