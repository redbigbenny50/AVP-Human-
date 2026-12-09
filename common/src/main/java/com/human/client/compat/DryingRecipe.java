package com.human.client.compat;

import com.human.common.gameplay.block.HoneyLiquidBlock;
import com.human.common.gameplay.block.LatexCauldronBlock;
import com.human.common.gameplay.block.LatexLiquidBlock;
import com.human.common.registry.init.HumanFluids;
import com.human.common.registry.init.block.CoreBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/**
 * Liquids that harden on their own, for JEI and REI: latex and honey source blocks, and a full latex cauldron
 * ({@link LatexLiquidBlock}, {@link HoneyLiquidBlock}, {@link LatexCauldronBlock}). Only source blocks harden. Times
 * are averages at the default random tick speed: about one random tick per 68 seconds per block with a 50% chance each.
 */
public record DryingRecipe(
    Fluid liquid,
    ItemStack vessel,
    Component how,
    ItemStack result
) {

    public static List<DryingRecipe> all() {
        return List.of(
            new DryingRecipe(
                HumanFluids.LATEX.get(),
                ItemStack.EMPTY,
                Component.literal("Left standing as a source block: hardens in about 2 minutes"),
                new ItemStack(CoreBlocks.LATEX_BLOCK.get())
            ),
            new DryingRecipe(
                HumanFluids.LATEX.get(),
                new ItemStack(Items.CAULDRON),
                Component.literal("A full cauldron cures in about 2 minutes, then right-click it"),
                new ItemStack(CoreBlocks.LATEX_BLOCK.get())
            ),
            new DryingRecipe(
                HumanFluids.HONEY.get(),
                ItemStack.EMPTY,
                Component.literal("Left standing as a source block: hardens in about 2 minutes"),
                new ItemStack(Items.HONEY_BLOCK)
            )
        );
    }
}
