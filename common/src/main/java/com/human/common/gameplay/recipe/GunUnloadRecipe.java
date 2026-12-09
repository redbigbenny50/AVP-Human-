package com.human.common.gameplay.recipe;

import com.human.common.gameplay.item.GunItem;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.HumanRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * Strips the loaded ammunition out of a gun placed alone in a crafting grid. Every other component survives; the rounds
 * are not returned. Custom because a JSON recipe cannot copy the input's components to its output.
 */
public class GunUnloadRecipe extends CustomRecipe {

    public GunUnloadRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, @NotNull Level level) {
        var gun = findSingleLoadedGun(input);

        return gun != null;
    }

    @Override
    public @NotNull ItemStack assemble(CraftingInput input, HolderLookup.@NotNull Provider registries) {
        var gun = findSingleLoadedGun(input);

        if (gun == null) {
            return ItemStack.EMPTY;
        }

        var unloaded = gun.copy();

        unloaded.set(HumanDataComponents.AMMUNITION.get(), 0);

        return unloaded;
    }

    /** Exactly one item, a gun with something still loaded, so an empty gun does not look like a valid recipe. */
    private static ItemStack findSingleLoadedGun(CraftingInput input) {
        ItemStack found = null;

        for (var slot = 0; slot < input.size(); slot++) {
            var itemStack = input.getItem(slot);

            if (itemStack.isEmpty()) {
                continue;
            }

            if (found != null) {
                return null;
            }

            found = itemStack;
        }

        if (found == null || !(found.getItem() instanceof GunItem)) {
            return null;
        }

        return found.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0) > 0 ? found : null;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public @NotNull RecipeSerializer<?> getSerializer() {
        return HumanRecipes.GUN_UNLOAD_RECIPE_SERIALIZER.get();
    }
}
