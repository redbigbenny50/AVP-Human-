package com.human.common.gameplay.storage;

import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;

/**
 * Whether an item holds something: a full crate, drive bay or fabricator, a filled shulker box or bundle, a tank or
 * controller with fluid or batteries. Anything that uses up items must refuse these unless it carries the contents on.
 * Wider than {@link StoredContents#isProtected}, which only covers our own dropped items.
 */
public final class ContentsRules {

    private ContentsRules() {}

    public static boolean holdsContents(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        if (StoredContents.isProtected(stack)) {
            return true;
        }

        var container = stack.get(DataComponents.CONTAINER);

        if (container != null && container.nonEmptyStream().findAny().isPresent()) {
            return true;
        }

        var bundle = stack.get(DataComponents.BUNDLE_CONTENTS);

        if (bundle != null && !bundle.isEmpty()) {
            return true;
        }

        var fluid = stack.get(HumanDataComponents.FLUID_CONTENT.get());

        return fluid != null && !fluid.isEmpty();
    }
}
