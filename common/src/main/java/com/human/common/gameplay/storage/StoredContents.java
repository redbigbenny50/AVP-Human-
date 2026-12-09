package com.human.common.gameplay.storage;

import com.human.common.gameplay.fabrication.DriveBayItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * One rule for every item that carries a block's contents: a full storage crate, a fabricator, a drive bay with SSDs or
 * blueprints. Such an item is never destroyed as a dropped item and never used up by a machine. Ask here rather than
 * checking item types, so a new storage block is added once.
 */
public final class StoredContents {

    private StoredContents() {}

    public static boolean isProtected(ItemStack stack) {
        if (CrateItem.hasContents(stack)) {
            return true;
        }

        if (stack.getItem() instanceof DriveBayItem || stack.getItem() instanceof com.human.common.gameplay.fabrication.FabricatorItem) {
            var container = stack.get(DataComponents.CONTAINER);

            return container != null && container.nonEmptyStream().findAny().isPresent();
        }

        // Any of our machines broken with items, cards or fluid in it carries them (KeptContents), so it is protected
        // too.
        if (
            stack.getItem() instanceof net.minecraft.world.item.BlockItem
                && com.human.Human.MOD_ID.equals(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace()
                )
        ) {
            var container = stack.get(DataComponents.CONTAINER);
            var fluid = stack.get(com.human.common.registry.init.HumanDataComponents.FLUID_CONTENT.get());

            return container != null && container.nonEmptyStream().findAny().isPresent() || fluid != null && !fluid.isEmpty();
        }

        return false;
    }
}
