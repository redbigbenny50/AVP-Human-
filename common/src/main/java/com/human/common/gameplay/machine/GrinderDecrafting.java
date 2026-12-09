package com.human.common.gameplay.machine;

import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The grinder as a decrafting table: back to the original ingredients, for anything with a crafting recipe and no
 * grinding recipe of its own, plus netherite gear (its ingot and the diamond base's decraft; the template is not
 * returned). To limit exploits the cheapest recipe wins (ties to the lowest id), batches decraft whole, recipes that
 * leave something behind are skipped, and {@code #avp_human:no_decraft} excludes items. Outputs scale with durability
 * left (rolled as a chance), never below one of the main material; enchantments are lost. Plans are cached per item.
 */
public final class GrinderDecrafting {

    /** What decrafting one batch of an item gives back at full durability. */
    public record Plan(
        int inputCount,
        List<ItemStack> outputs,
        Item mainMaterial
    ) {}

    /**
     * Plans per recipe manager. In single-player the client and the server each have their own, and a /reload makes a
     * new one - keyed like this, neither ever wipes the other's plans, and old managers are dropped with their plans.
     */
    private static final Map<RecipeManager, Map<Item, Optional<Plan>>> CACHE = new java.util.WeakHashMap<>();

    private GrinderDecrafting() {}

    /** The plan for this item, or null when it cannot be decrafted. */
    public static synchronized @Nullable Plan plan(Level level, ItemStack stack) {
        if (stack.isEmpty() || stack.is(HumanItemTags.NO_DECRAFT)) {
            return null;
        }

        // Anything still holding something (a full crate, shulker box, tank with fluid) would lose its contents, so the
        // grinder
        // never takes one. Empty ones decraft as normal.
        if (com.human.common.gameplay.storage.ContentsRules.holdsContents(stack)) {
            return null;
        }

        var plans = CACHE.computeIfAbsent(level.getRecipeManager(), manager -> new HashMap<>());

        return plans.computeIfAbsent(stack.getItem(), item -> Optional.ofNullable(build(level, item, new HashSet<>()))).orElse(null);
    }

    private static @Nullable Plan build(Level level, Item item, Set<Item> visiting) {
        if (!visiting.add(item)) {
            return null;
        }

        var crafting = cheapestCrafting(level, item);

        return crafting != null ? crafting : smithing(level, item, visiting);
    }

    // ------------------------------------------------------------------------------------------------------------
    // The crafting table
    // ------------------------------------------------------------------------------------------------------------

    private static @Nullable Plan cheapestCrafting(Level level, Item item) {
        Plan best = null;
        var bestCost = Double.MAX_VALUE;
        String bestId = null;

        for (RecipeHolder<CraftingRecipe> holder : level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            var recipe = holder.value();
            var result = recipe.getResultItem(level.registryAccess());

            if (result.isEmpty() || result.getItem() != item || recipe.isSpecial()) {
                continue;
            }

            var counts = new LinkedHashMap<Item, Integer>();
            var usable = true;

            for (var ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) {
                    continue;
                }

                var options = ingredient.getItems();

                if (options.length == 0) {
                    usable = false;
                    break;
                }

                var first = options[0].getItem();

                // A recipe that hands something back (a bucket) would give it again here: the cake duplication.
                if (first.hasCraftingRemainingItem()) {
                    usable = false;
                    break;
                }

                counts.merge(first, 1, Integer::sum);
            }

            if (!usable || counts.isEmpty()) {
                continue;
            }

            var total = counts.values().stream().mapToInt(Integer::intValue).sum();
            var cost = total / (double) result.getCount();
            var id = holder.id().toString();

            if (cost < bestCost || cost == bestCost && id.compareTo(bestId) < 0) {
                bestCost = cost;
                bestId = id;
                best = toPlan(result.getCount(), counts);
            }
        }

        return best;
    }

    private static Plan toPlan(int inputCount, Map<Item, Integer> counts) {
        var outputs = new ArrayList<ItemStack>();
        Item main = null;
        var mainCount = -1;

        for (var entry : counts.entrySet()) {
            outputs.add(new ItemStack(entry.getKey(), entry.getValue()));

            if (entry.getValue() > mainCount) {
                mainCount = entry.getValue();
                main = entry.getKey();
            }
        }

        return new Plan(inputCount, List.copyOf(outputs), main);
    }

    // ------------------------------------------------------------------------------------------------------------
    // The smithing table - netherite
    // ------------------------------------------------------------------------------------------------------------

    /**
     * The smithing upgrade that makes this item gives back its addition (the netherite ingot) plus what its base (the
     * diamond item) decrafts into. The template stays consumed.
     */
    private static @Nullable Plan smithing(Level level, Item item, Set<Item> visiting) {
        for (var holder : level.getRecipeManager().getAllRecipesFor(RecipeType.SMITHING)) {
            if (!(holder.value() instanceof SmithingTransformRecipe recipe)) {
                continue;
            }

            if (recipe.getResultItem(level.registryAccess()).getItem() != item) {
                continue;
            }

            Item base = null;
            Item addition = null;

            // The recipe keeps its ingredients private; it answers "is this the base / the addition?" instead.
            for (var candidate : BuiltInRegistries.ITEM) {
                if (candidate == Items.AIR) {
                    continue;
                }

                var probe = new ItemStack(candidate);

                if (base == null && recipe.isBaseIngredient(probe)) {
                    base = candidate;
                } else if (addition == null && recipe.isAdditionIngredient(probe)) {
                    addition = candidate;
                }

                if (base != null && addition != null) {
                    break;
                }
            }

            if (base == null || addition == null) {
                continue;
            }

            var counts = new LinkedHashMap<Item, Integer>();

            counts.put(addition, 1);

            var basePlan = build(level, base, visiting);

            if (basePlan != null) {
                for (var output : basePlan.outputs()) {
                    counts.merge(output.getItem(), output.getCount(), Integer::sum);
                }
            } else {
                counts.merge(base, 1, Integer::sum);
            }

            return toPlan(1, counts);
        }

        return null;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Rolling the outputs
    // ------------------------------------------------------------------------------------------------------------

    /**
     * What one decraft of {@code input} gives: every output scaled by the durability left, the fraction rolled as a
     * chance, and at least one of the main material.
     */
    public static List<ItemStack> roll(Plan plan, ItemStack input, RandomSource random) {
        var fraction = 1.0D;

        if (input.isDamageableItem() && input.getMaxDamage() > 0) {
            fraction = Math.max(0.0D, 1.0D - input.getDamageValue() / (double) input.getMaxDamage());
        }

        var results = new ArrayList<ItemStack>();

        for (var output : plan.outputs()) {
            var expected = output.getCount() * fraction;
            var count = (int) Math.floor(expected);

            if (random.nextDouble() < expected - count) {
                count++;
            }

            // At least one of the main material returns.
            if (output.getItem() == plan.mainMaterial()) {
                count = Math.max(1, count);
            }

            if (count > 0) {
                results.add(new ItemStack(output.getItem(), count));
            }
        }

        return results;
    }
}
