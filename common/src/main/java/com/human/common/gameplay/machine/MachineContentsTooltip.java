package com.human.common.gameplay.machine;

import com.human.common.gameplay.item.canister.UniversalCanisterItem;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Tooltip lines for a machine broken with something in it: how many stacks it holds, its fluid, and that its settings
 * are kept. Nothing is added for an empty, untouched machine.
 */
public final class MachineContentsTooltip {

    private MachineContentsTooltip() {}

    public static void append(ItemStack stack, List<Component> lines) {
        var container = stack.get(DataComponents.CONTAINER);

        if (container != null) {
            var stacks = container.nonEmptyStream().count();

            if (stacks > 0) {
                lines.add(Component.translatable("tooltip.avp_human.machine.kept.items", stacks).withStyle(ChatFormatting.GRAY));
            }
        }

        var fluid = stack.get(HumanDataComponents.FLUID_CONTENT.get());

        if (fluid != null && !fluid.isEmpty()) {
            lines.add(
                Component.translatable(
                    "tooltip.avp_human.machine.kept.fluid",
                    UniversalCanisterItem.fluidName(fluid.fluid()),
                    fluid.amount()
                ).withStyle(ChatFormatting.GRAY)
            );
        }

        if (stack.has(HumanDataComponents.MACHINE_SETTINGS.get())) {
            lines.add(Component.translatable("tooltip.avp_human.machine.kept.settings").withStyle(ChatFormatting.DARK_GRAY));
        }
    }
}
