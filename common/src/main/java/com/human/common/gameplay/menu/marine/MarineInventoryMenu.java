package com.human.common.gameplay.menu.marine;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.entity.living.human.marine.MarineMode;
import com.human.common.registry.init.HumanMenuTypes;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The screen behind right-clicking a hired marine. Backed by the marine's inventory on the server and a throwaway
 * {@link SimpleContainer} on the client; the {@code MARINE_OWNED} component on synced stacks marks locked slots. The
 * command row uses button ids and a synced mode value so more commands can be added without changing the wire format.
 */
public class MarineInventoryMenu extends AbstractContainerMenu {

    /**
     * Rows in the marine's pack (two double chests). Only ever raise it: {@code readAdditionalSaveData} re-adds saved
     * stacks without checking, so lowering it would silently drop items past the new end.
     */
    public static final int MARINE_ROW_COUNT = 12;

    /**
     * Rows visible at once: five rows plus the command strip and player inventory fill 228 of the 240 GUI pixels
     * Minecraft guarantees.
     */
    public static final int VISIBLE_MARINE_ROW_COUNT = 5;

    public static final int COLUMN_COUNT = 9;

    public static final int MARINE_SLOT_COUNT = MARINE_ROW_COUNT * COLUMN_COUNT;

    public static final int SLOT_SIZE = 18;

    /** Height of the command strip above the marine's slots; the whole panel must fit in 240 GUI pixels. */
    public static final int COMMAND_STRIP_HEIGHT = 24;

    public static final int BUTTON_TOGGLE_MODE = 0;

    public static final int BUTTON_END_CONTRACT = 1;

    public static final int BUTTON_TOGGLE_SENTRY = 2;

    public static final int MODE_FOLLOW = 0;

    public static final int MODE_HOLD = 1;

    public static final int MODE_SENTRY = 2;

    public static final int MARINE_SLOTS_Y = 18 + COMMAND_STRIP_HEIGHT;

    private static final int PLAYER_INVENTORY_Y = 121 + COMMAND_STRIP_HEIGHT;

    private static final int PLAYER_HOTBAR_Y = 179 + COMMAND_STRIP_HEIGHT;

    public static final int SLOTS_X = 8;

    private final Container container;

    /** Server side only; the client half of a menu never has an entity. */
    private final @Nullable Marine marine;

    /**
     * Mirror of the marine's mode for the client. On the server the data slot reads straight through to the marine, so
     * this field is only ever written by the incoming sync.
     */
    private int mode;

    private final DataSlot modeDataSlot;

    public MarineInventoryMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(MARINE_SLOT_COUNT), null);
    }

    public MarineInventoryMenu(int containerId, Inventory playerInventory, Container container, @Nullable Marine marine) {
        super(HumanMenuTypes.MARINE_INVENTORY.get(), containerId);

        checkContainerSize(container, MARINE_SLOT_COUNT);

        this.container = container;
        this.marine = marine;

        container.startOpen(playerInventory.player);

        addMarineSlots(container);
        addPlayerInventorySlots(playerInventory);
        addPlayerHotbarSlots(playerInventory);

        this.modeDataSlot = addDataSlot(new DataSlot() {

            @Override
            public int get() {
                return marine != null
                    ? modeToIndex(marine.getMode())
                    : mode;
            }

            @Override
            public void set(int value) {
                mode = value;
            }
        });
    }

    public static int modeToIndex(MarineMode marineMode) {
        if (marineMode == MarineMode.SENTRY) {
            return MODE_SENTRY;
        }

        return marineMode == MarineMode.HOLD
            ? MODE_HOLD
            : MODE_FOLLOW;
    }

    /** The marine this menu is for, or null on the client. */
    public @Nullable Marine getMarine() {
        return marine;
    }

    /** The mode as the client currently understands it, for labelling the command button. */
    public int getModeIndex() {
        return modeDataSlot.get();
    }

    /** Whether ending the contract is allowed; mirrors the server's check so the button can be greyed out. */
    public boolean canEndContract() {
        for (var slotIndex = 0; slotIndex < MARINE_SLOT_COUNT; slotIndex++) {
            var itemStack = slots.get(slotIndex).getItem();

            if (!itemStack.isEmpty() && !MarineInventorySlot.isIssuedGear(itemStack)) {
                return false;
            }
        }

        return true;
    }

    /**
     * Handles a press in the command row, through vanilla's container-button packet (already validated against the
     * open menu), so a new command is just another case here.
     */
    @Override
    public boolean clickMenuButton(@NotNull Player player, int buttonId) {
        if (marine == null || !marine.isLeader(player)) {
            return false;
        }

        if (buttonId == BUTTON_TOGGLE_MODE) {
            // Toggling follow/hold stands a sentry down: the three are one setting, not a mode plus a flag.
            marine.setMode(marine.getMode() == MarineMode.FOLLOW ? MarineMode.HOLD : MarineMode.FOLLOW);

            return true;
        }

        if (buttonId == BUTTON_TOGGLE_SENTRY) {
            if (marine.isSentry()) {
                marine.endSentry();
            } else {
                // Posted where it stands, so a player positions a sentry by walking it there.
                marine.beginSentry();
            }

            return true;
        }

        if (buttonId == BUTTON_END_CONTRACT) {
            // Refused while the pack holds anything the player put there. Re-checked here rather than trusting the
            // client's greyed-out button.
            if (marine.carriesPlayerItems()) {
                return false;
            }

            marine.endContract();

            return true;
        }

        return false;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int slotIndex) {
        var slot = slots.get(slotIndex);

        // mayPickup makes shift-click respect the lock; moveItemStackTo only checks the destination slots.
        if (!slot.hasItem() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }

        var itemStack = slot.getItem();
        var originalItemStack = itemStack.copy();

        if (slotIndex < MARINE_SLOT_COUNT) {
            if (!moveItemStackTo(itemStack, MARINE_SLOT_COUNT, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(itemStack, 0, MARINE_SLOT_COUNT, false)) {
            return ItemStack.EMPTY;
        }

        if (itemStack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }

        return originalItemStack;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(@NotNull Player player) {
        super.removed(player);

        container.stopOpen(player);

        if (marine != null) {
            marine.setContainerOpen(false);
        }
    }

    /**
     * Registers every pack slot, including rows scrolled off the window, so a slot index maps to one inventory index
     * for the life of the screen and never depends on scroll position.
     */
    private void addMarineSlots(Container container) {
        for (var row = 0; row < MARINE_ROW_COUNT; row++) {
            for (var column = 0; column < COLUMN_COUNT; column++) {
                var slot = new MarineInventorySlot(
                    container,
                    column + row * COLUMN_COUNT,
                    row,
                    SLOTS_X + column * SLOT_SIZE,
                    MARINE_SLOTS_Y + row * SLOT_SIZE
                );

                addSlot(slot);
            }
        }
    }

    private void addPlayerInventorySlots(Inventory playerInventory) {
        for (var row = 0; row < 3; row++) {
            for (var column = 0; column < COLUMN_COUNT; column++) {
                addSlot(
                    new Slot(
                        playerInventory,
                        column + row * COLUMN_COUNT + COLUMN_COUNT,
                        SLOTS_X + column * SLOT_SIZE,
                        PLAYER_INVENTORY_Y + row * SLOT_SIZE
                    )
                );
            }
        }
    }

    private void addPlayerHotbarSlots(Inventory playerInventory) {
        for (var column = 0; column < COLUMN_COUNT; column++) {
            addSlot(new Slot(playerInventory, column, SLOTS_X + column * SLOT_SIZE, PLAYER_HOTBAR_Y));
        }
    }
}
