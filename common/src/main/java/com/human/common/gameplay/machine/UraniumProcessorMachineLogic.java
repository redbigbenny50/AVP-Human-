package com.human.common.gameplay.machine;

import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import com.human.common.gameplay.recipe.UraniumDustSmelting;
import com.human.common.gameplay.recipe.UraniumProcessingRecipe;
import com.human.common.registry.init.HumanRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The Uranium Processor ([stated] Nov 12): four lead chambers on a rotor, each holding one input slot. A run takes ONE
 * item from each chamber it uses:
 * <ul>
 * <li>an item with an {@code avp_human:uranium_processing} recipe groups its chambers by the recipe's {@code chambers}
 * count - our autunite dust needs all four for one uranium ingot;</li>
 * <li>any other {@code c:dusts/uranium} makes, per chamber, what its own mod's smelting makes from one dust (four of a
 * 1:1 dust make four ingots) - {@link UraniumDustSmelting};</li>
 * <li>anything else is never accepted, so it can't clog a chamber.</li>
 * </ul>
 * [stated] Nov 12 - "only one mods dusts go in at a time": every chamber holds the same item. The chambers refuse a
 * different item (menu and automation), and if mixed chambers ever exist anyway - an older world, a command - the
 * machine does not run until they are sorted, rather than guessing. A run only starts when its output fits.
 * <h2>COST</h2> {@link #work} runs every tick: four slots against a handful of recipes and one cached map lookup.
 * Nothing is allocated while the chambers are empty.
 */
public final class UraniumProcessorMachineLogic implements MachineLogic {

    /** What one run would do: how many to take from each chamber, what comes out, and how long it takes. */
    private record Plan(
        int[] take,
        List<ItemStack> outputs,
        int time
    ) {}

    @Override
    public int work(ElectricMachineBlockEntity machine, Level level) {
        var plan = plan(machine, level);

        return plan != null && machine.canInsertOutputs(plan.outputs()) ? plan.time() : 0;
    }

    @Override
    public void finish(ElectricMachineBlockEntity machine, Level level) {
        var plan = plan(machine, level);

        if (plan == null || !machine.canInsertOutputs(plan.outputs())) {
            return;
        }

        for (var chamber = 0; chamber < plan.take().length; chamber++) {
            if (plan.take()[chamber] > 0) {
                machine.getInput(chamber).shrink(plan.take()[chamber]);
            }
        }

        machine.insertOutputs(plan.outputs());
    }

    @Override
    public boolean accepts(ElectricMachineBlockEntity machine, Level level, ItemStack stack) {
        return !stack.isEmpty() && (recipeFor(level, stack) != null || !UraniumDustSmelting.resultFor(level, stack).isEmpty());
    }

    private static @Nullable Plan plan(ElectricMachineBlockEntity machine, Level level) {
        var chambers = machine.getInputCount();
        var anything = false;

        for (var chamber = 0; chamber < chambers; chamber++) {
            if (!machine.getInput(chamber).isEmpty()) {
                anything = true;
                break;
            }
        }

        if (!anything) {
            return null;
        }

        // One dust at a time: mixed chambers never run.
        ItemStack kind = ItemStack.EMPTY;

        for (var chamber = 0; chamber < chambers; chamber++) {
            var held = machine.getInput(chamber);

            if (held.isEmpty()) {
                continue;
            }

            if (kind.isEmpty()) {
                kind = held;
            } else if (!ItemStack.isSameItemSameComponents(kind, held)) {
                return null;
            }
        }

        var take = new int[chambers];
        var grouped = new boolean[chambers];
        var outputs = new ArrayList<ItemStack>();
        var time = 0;

        for (var first = 0; first < chambers; first++) {
            var stack = machine.getInput(first);

            if (grouped[first] || stack.isEmpty()) {
                continue;
            }

            // Every chamber holding the same item as this one.
            var group = new ArrayList<Integer>(chambers);

            for (var other = first; other < chambers; other++) {
                var held = machine.getInput(other);

                if (!grouped[other] && !held.isEmpty() && ItemStack.isSameItemSameComponents(held, stack)) {
                    grouped[other] = true;
                    group.add(other);
                }
            }

            var recipe = recipeFor(level, stack);

            if (recipe != null) {
                var processing = recipe.value();
                var runs = group.size() / processing.getChambers();

                if (runs > 0) {
                    for (var used = 0; used < runs * processing.getChambers(); used++) {
                        take[group.get(used)] = 1;
                    }

                    add(outputs, processing.getResult(), runs);
                    time = Math.max(time, processing.getTime());
                }

                continue;
            }

            var smelted = UraniumDustSmelting.resultFor(level, stack);

            if (!smelted.isEmpty()) {
                for (var chamber : group) {
                    take[chamber] = 1;
                }

                add(outputs, smelted, group.size());
                time = Math.max(time, UraniumProcessingRecipe.DEFAULT_TIME);
            }
        }

        return outputs.isEmpty() ? null : new Plan(take, outputs, time);
    }

    /** Adds {@code times} of a result, merged into a matching stack already planned. */
    private static void add(List<ItemStack> outputs, ItemStack result, int times) {
        var count = result.getCount() * times;

        for (var planned : outputs) {
            if (ItemStack.isSameItemSameComponents(planned, result)) {
                planned.grow(count);
                return;
            }
        }

        outputs.add(result.copyWithCount(count));
    }

    private static @Nullable RecipeHolder<UraniumProcessingRecipe> recipeFor(Level level, ItemStack stack) {
        for (var holder : level.getRecipeManager().getAllRecipesFor(HumanRecipes.URANIUM_PROCESSING_TYPE.get())) {
            if (holder.value().getIngredient().test(stack)) {
                return holder;
            }
        }

        return null;
    }
}
