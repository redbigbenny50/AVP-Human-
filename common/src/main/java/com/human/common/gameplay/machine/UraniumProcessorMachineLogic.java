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
 * The Uranium Processor: four lead chambers, one input slot each; a run takes one item from each chamber it uses. An
 * {@code avp_human:uranium_processing} recipe groups chambers by its {@code chambers} count; any other {@code
 * c:dusts/uranium} makes per chamber what its smelting makes ({@link UraniumDustSmelting}); anything else is refused.
 * Every chamber holds the same item, and mixed chambers (old world, command) never run until sorted. {@link #work} runs
 * every tick but allocates nothing while the chambers are empty.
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
