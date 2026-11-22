package com.human.common.gameplay.geologist;

import com.human.common.registry.init.HumanGeologist;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The Geology Table's menu. Slot positions are the APPROVED mockup's ([stated] Nov 17,
 * geology_table_screen_mockup.png): the input at 44,35, two rows of three outputs at 98/116/134 by 26/44, the player's
 * inventory at 8,84 and the hotbar at 8,142 - the vanilla 176 x 166 layout.
 */
public class GeologyTableMenu extends AbstractContainerMenu {

    private static final int[][] OUTPUT_POSITIONS = { { 98, 26 }, { 116, 26 }, { 134, 26 }, { 98, 44 }, { 116, 44 }, { 134, 44 } };

    private final Container table;

    private final ContainerData data;

    /** Client side: an empty copy, filled by the server's slot and data sync. */
    public GeologyTableMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(GeologyTableBlockEntity.SLOTS), new SimpleContainerData(3));
    }

    public GeologyTableMenu(int id, Inventory inventory, Container table, ContainerData data) {
        super(HumanGeologist.TABLE_MENU.get(), id);
        checkContainerSize(table, GeologyTableBlockEntity.SLOTS);
        this.table = table;
        this.data = data;
        table.startOpen(inventory.player);

        addSlot(new Slot(table, GeologyTableBlockEntity.INPUT, 44, 35) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                // The client's copy (a SimpleContainer) accepts anything; the server's table decides.
                return table.canPlaceItem(GeologyTableBlockEntity.INPUT, stack);
            }
        });

        for (int i = 0; i < GeologyTableBlockEntity.OUTPUTS; i++) {
            addSlot(new Slot(table, GeologyTableBlockEntity.FIRST_OUTPUT + i, OUTPUT_POSITIONS[i][0], OUTPUT_POSITIONS[i][1]) {

                @Override
                public boolean mayPlace(@NotNull ItemStack stack) {
                    return false;
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }

        addDataSlots(data);
    }

    /** 0 to 1, how far the current job is. */
    public float progress() {
        var total = data.get(1);
        return total <= 0 ? 0.0F : Math.min(1.0F, data.get(0) / (float) total);
    }

    /** What the table is doing - see {@link GeologyTableBlockEntity#KIND_ASSAY} and friends. */
    public int kind() {
        return data.get(2);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var original = stack.copy();
        var tableEnd = GeologyTableBlockEntity.SLOTS;
        var inventoryEnd = tableEnd + 36;

        if (index < tableEnd) {
            // From the table to the player.
            if (!moveItemStackTo(stack, tableEnd, inventoryEnd, true)) {
                return ItemStack.EMPTY;
            }
        } else if (slots.get(GeologyTableBlockEntity.INPUT).mayPlace(stack)) {
            // From the player to the input.
            if (!moveItemStackTo(stack, GeologyTableBlockEntity.INPUT, GeologyTableBlockEntity.INPUT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        if (stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }

        slot.onTake(player, stack);
        return original;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return table.stillValid(player);
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);
        table.stopOpen(player);
    }
}
