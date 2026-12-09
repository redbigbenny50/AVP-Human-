package com.human.common.gameplay.block_item;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;

/**
 * A block item drawn with a 3D model that must still stack. Not an AzureLib identity item: BLib stamps every new stack
 * of those with a random animation id ({@code AZ_ID}), so no two stacks are equal, and these items have no item
 * animation anyway. {@link #stripAnimationId} removes the id from old stacks in a player's inventory so they merge.
 */
public class StackableModelBlockItem extends BlockItem {

    public StackableModelBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void inventoryTick(@NotNull ItemStack stack, @NotNull Level level, @NotNull Entity entity, int slot, boolean selected) {
        super.inventoryTick(stack, level, entity, slot, selected);
        stripAnimationId(stack, level);
    }

    /** Server side only, so the client copy follows by the normal slot sync. */
    public static void stripAnimationId(ItemStack stack, Level level) {
        if (!level.isClientSide && stack.has(com.blib.mod.common.registry.init.BLibDataComponents.AZ_ID.get())) {
            stack.remove(com.blib.mod.common.registry.init.BLibDataComponents.AZ_ID.get());
        }
    }
}
