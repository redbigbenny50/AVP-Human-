package com.human.common.gameplay.harvest;

import com.human.common.registry.init.HumanRecipes;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The harvest products table, carried to clients by vanilla's recipe sync ([stated] Nov 13 - the recipe viewers list
 * every mob's products). Product files are server data and never reach a client on their own; recipes always do, and
 * always before JEI, REI and EMI load - so one recipe ({@code data/avp_human/recipe/harvest_products_table.json}) whose
 * NETWORK codec writes the server's current table is how the table gets there, rebuilt on every reload.
 * <p>
 * Not a real recipe: it matches nothing, makes nothing and stays out of the recipe book. On a singleplayer world
 * vanilla hands the object across without encoding it, so {@link #entries()} works the table out itself when it was not
 * decoded from the network.
 * </p>
 */
public final class HarvestTableRecipe implements Recipe<SingleRecipeInput> {

    /** One row: this mob gives {@code min}-{@code max} of this item for this tool (brush, shear, bowl or milk). */
    public record Entry(
        ResourceLocation entity,
        String tool,
        ResourceLocation item,
        int min,
        int max
    ) {}

    private final @Nullable List<Entry> decoded;

    private HarvestTableRecipe(@Nullable List<Entry> decoded) {
        this.decoded = decoded;
    }

    /** The table - as received from the server, or worked out here on the server (or a singleplayer client). */
    public List<Entry> entries() {
        return decoded != null ? decoded : HarvestProducts.listing();
    }

    @Override
    public boolean matches(@NotNull SingleRecipeInput input, @NotNull Level level) {
        return false;
    }

    @Override
    public @NotNull ItemStack assemble(@NotNull SingleRecipeInput input, HolderLookup.@NotNull Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public @NotNull ItemStack getResultItem(HolderLookup.@NotNull Provider registries) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return HumanRecipes.HARVEST_TABLE_SERIALIZER.get();
    }

    @Override
    public @NotNull RecipeType<?> getType() {
        return HumanRecipes.HARVEST_TABLE_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<HarvestTableRecipe> {

        /** The JSON holds nothing: the table is the server's live one, written when recipes are sent. */
        private static final MapCodec<HarvestTableRecipe> CODEC = MapCodec.unit(() -> new HarvestTableRecipe(null));

        private static final StreamCodec<RegistryFriendlyByteBuf, HarvestTableRecipe> STREAM_CODEC = StreamCodec.of(
            (buffer, recipe) -> {
                var entries = recipe.entries();
                buffer.writeVarInt(entries.size());
                for (var entry : entries) {
                    buffer.writeResourceLocation(entry.entity());
                    buffer.writeUtf(entry.tool());
                    buffer.writeResourceLocation(entry.item());
                    buffer.writeVarInt(entry.min());
                    buffer.writeVarInt(entry.max());
                }
            },
            buffer -> {
                var size = buffer.readVarInt();
                var entries = new ArrayList<Entry>(size);
                for (var index = 0; index < size; index++) {
                    entries.add(
                        new Entry(
                            buffer.readResourceLocation(),
                            buffer.readUtf(),
                            buffer.readResourceLocation(),
                            buffer.readVarInt(),
                            buffer.readVarInt()
                        )
                    );
                }
                return new HarvestTableRecipe(List.copyOf(entries));
            }
        );

        @Override
        public @NotNull MapCodec<HarvestTableRecipe> codec() {
            return CODEC;
        }

        @Override
        public @NotNull StreamCodec<RegistryFriendlyByteBuf, HarvestTableRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
