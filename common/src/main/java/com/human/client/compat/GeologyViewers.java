package com.human.client.compat;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerCategory;
import com.blib.api.client.viewer.v1.ViewerPage;
import com.blib.api.client.viewer.v1.ViewerSlot;
import com.human.Human;
import com.human.common.gameplay.geologist.GeologyRecipe;
import com.human.common.registry.init.HumanGeologist;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * [stated] Oct 24 - recipe viewers are part of every build. The Geology Table's tab on JEI, REI and EMI alike (through
 * BLib's shared viewer layer): one page per {@link GeologyRecipe}, read from the recipes the client already has, so a
 * data pack's own recipes show too.
 * <ul>
 * <li>An <b>assay</b> page: the ores in, its possible impurities out, each with its chance and amount. The main output
 * is the ore's own drop with Fortune III - it depends on the ore's loot table, which only the server has, so a note
 * says so rather than a guessed item.</li>
 * <li>A <b>sieve</b> or <b>crack</b> page: everything it can give, each with its chance and amount.</li>
 * </ul>
 */
public final class GeologyViewers {

    public static final ResourceLocation GEOLOGY = ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, "geology");

    private GeologyViewers() {}

    public static void register() {
        BLibViewers.registerCategory(
            new ViewerCategory(
                GEOLOGY,
                Component.literal("Geology Table"),
                () -> new ItemStack(HumanGeologist.TABLE_ITEM.get()),
                () -> List.of(new ItemStack(HumanGeologist.TABLE_ITEM.get()))
            )
        );
        BLibViewers.registerPages(GeologyViewers::pages);
    }

    private static List<ViewerPage> pages() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return List.of();
        }

        var recipes = new ArrayList<>(
            level.getRecipeManager().getAllRecipesFor(HumanGeologist.GEOLOGY_TYPE.get()).stream().map(holder -> holder.value()).toList()
        );
        // Assays first, then sieves, then cracks; within each, the catch-all list last.
        recipes.sort(Comparator.comparingInt((GeologyRecipe r) -> order(r.getKind())).thenComparingInt(r -> -r.getPriority()));

        var pages = new ArrayList<ViewerPage>();
        for (var recipe : recipes) {
            var inputs = List.of(ViewerSlot.of(List.of(recipe.getIngredient().getItems())));
            var outputs = new ArrayList<ViewerSlot>();
            for (var result : recipe.getResults()) {
                outputs.add(ViewerSlot.of(result.stack().copyWithCount(result.highest())).withTooltip(describe(result)));
            }

            var notes = new ArrayList<Component>();
            if (recipe.isAssay()) {
                notes.add(Component.literal("Gives the ore's own drop as if mined with Fortune III - never fewer than 2."));
                if (!outputs.isEmpty()) {
                    notes.add(Component.literal("Plus at most ONE impurity a job.").withStyle(ChatFormatting.GRAY));
                }
                if (recipe.getPriority() < 0) {
                    notes.add(Component.literal("Any ore without a list of its own.").withStyle(ChatFormatting.GRAY));
                }
            } else if (GeologyRecipe.SIEVE.equals(recipe.getKind())) {
                notes.add(Component.literal("Sieving: each find rolls on its own; the input is used up."));
            } else {
                notes.add(Component.literal("Cracking: each find rolls on its own."));
            }

            pages.add(new ViewerPage(GEOLOGY, inputs, outputs, notes, recipe.getTime()));
        }
        return pages;
    }

    private static int order(String kind) {
        return switch (kind) {
            case GeologyRecipe.SIEVE -> 1;
            case GeologyRecipe.CRACK -> 2;
            default -> 0;
        };
    }

    /** "12% chance, 1-3" - or "Always" for a sure thing. */
    private static Component describe(GeologyRecipe.Result result) {
        var amount = result.lowest() == result.highest() ? String.valueOf(result.lowest()) : result.lowest() + "-" + result.highest();
        if (result.chance() >= 1.0F) {
            return Component.literal("Always, " + amount).withStyle(ChatFormatting.GOLD);
        }
        var percent = result.chance() * 100.0F;
        var shown = percent < 1.0F ? String.format(Locale.ROOT, "%.1f", percent) : String.valueOf(Math.round(percent));
        return Component.literal(shown + "% chance, " + amount).withStyle(ChatFormatting.GOLD);
    }
}
