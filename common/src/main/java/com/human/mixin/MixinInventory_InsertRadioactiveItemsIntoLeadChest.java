package com.human.mixin;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.common.registry.init.item.HumanBlockItems;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Inventory.class)
public class MixinInventory_InsertRadioactiveItemsIntoLeadChest {

    @Shadow
    @Final
    public Player player;

    @Shadow
    @Final
    public NonNullList<ItemStack> items;

    @Inject(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true)
    private void onAddItem(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!stack.is(HumanItemTags.RADIOACTIVE_ITEMS)) {
            return;
        }

        for (ItemStack inventoryItemStack : items) {
            if (!inventoryItemStack.is(HumanBlockItems.LEAD_CHEST.get()))
                continue;

            insertItemIntoLeadChest(inventoryItemStack, stack);

            if (stack.isEmpty())
                cir.setReturnValue(true);
        }
    }

    @Inject(method = "setItem", at = @At("HEAD"), cancellable = true)
    private void onSetItem(int slot, ItemStack stack, CallbackInfo ci) {
        // Server only: the client gets the result in slot packets, and doing it there too made its chest copy drift.
        if (!stack.is(HumanItemTags.RADIOACTIVE_ITEMS) || player.level().isClientSide())
            return;

        for (ItemStack inventoryItemStack : items) {
            if (!inventoryItemStack.is(HumanBlockItems.LEAD_CHEST.get()))
                continue;

            insertItemIntoLeadChest(inventoryItemStack, stack);

            if (stack.isEmpty()) {
                ci.cancel();
                // The slot still holds what was there before. Empty it, or a swap (cursor or number key) left that
                // item both in the slot and on the cursor.
                ((Inventory) (Object) this).setItem(slot, ItemStack.EMPTY);
                return;
            }
        }
    }

    @Unique
    private void insertItemIntoLeadChest(ItemStack leadChestItemStack, ItemStack toAddItemStack) {
        var oldLeadChestItems = leadChestItemStack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyItemsCopy(); // copies:
                                                                                                                                            // the
                                                                                                                                            // component
                                                                                                                                            // is
                                                                                                                                            // immutable
                                                                                                                                            // and
                                                                                                                                            // must
                                                                                                                                            // be
                                                                                                                                            // set
                                                                                                                                            // anew
        NonNullList<ItemStack> newLeadChestItems = NonNullList.create();

        int remainingToAdd = toAddItemStack.getCount();

        if (BLibEntityPredicates.isInvulnerable(player)) {
            return;
        }

        for (var oldLeadChestItem : oldLeadChestItems) {
            if (
                oldLeadChestItem.isStackable() && net.minecraft.world.item.ItemStack.isSameItemSameComponents(
                    oldLeadChestItem,
                    toAddItemStack
                )
            ) {
                var remainingToStack = oldLeadChestItem.getMaxStackSize() - oldLeadChestItem.getCount();
                if (remainingToStack > 0 && remainingToAdd > 0) {
                    var toAdd = Math.min(remainingToStack, remainingToAdd);
                    oldLeadChestItem.grow(toAdd);
                    remainingToAdd -= toAdd;
                    toAddItemStack.shrink(toAdd);
                }
            }
            newLeadChestItems.add(oldLeadChestItem);
        }

        if (remainingToAdd > 0 && newLeadChestItems.size() < 27) {
            var copyToAdd = toAddItemStack.copyAndClear();

            if (newLeadChestItems.add(copyToAdd) && player instanceof ServerPlayer serverPlayer)
                CriteriaTriggers.INVENTORY_CHANGED.trigger(serverPlayer, serverPlayer.getInventory(), copyToAdd);
        }

        leadChestItemStack.applyComponents(
            DataComponentPatch.builder()
                .set(DataComponents.CONTAINER, ItemContainerContents.fromItems(newLeadChestItems))
                .build()
        );
    }
}
