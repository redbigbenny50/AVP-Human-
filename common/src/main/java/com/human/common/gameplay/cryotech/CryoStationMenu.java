package com.human.common.gameplay.cryotech;

import com.human.common.registry.init.HumanCryotech;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

/**
 * The Cryo Station's screen ([stated] Dec 2, built to the approved mockup cryo_station_gui_mockup.png): a MUTHUR panel
 * with three tabs down the left - Cryofluid, Cryogel and Frost Coating ({@link CryoStationJob}) - a top and a bottom
 * input joined to one output, a progress bar, and two lines saying what goes in each slot.
 * <p>
 * Hand use only ([stated] "It cant be automated so the trade off is no automation"): the station keeps nothing, so
 * whatever is in its slots goes back to the player when the screen closes, and a job runs only while the screen is open
 * - on the server, advanced from {@link #broadcastChanges()} once a game tick, as the Geneticist Station does.
 * </p>
 */
public class CryoStationMenu extends AbstractContainerMenu {

    public static final int TOP_SLOT = 0;

    public static final int BOTTOM_SLOT = 1;

    public static final int OUTPUT_SLOT = 2;

    private static final int PLAYER_START = 3;

    /** Title row above the panel, as on the Geneticist Station; everything below it is moved down. */
    public static final int TOP = 11;

    /** The tab column left of the frame, as on the Electronics Workstation; every slot is moved right by it. */
    public static final int FRAME_X = 26;

    // Slot spots inside the frame (frame coordinates), measured off the approved mockup.
    public static final int TOP_X = 26;

    public static final int TOP_Y = 30;

    public static final int BOTTOM_X = 26;

    public static final int BOTTOM_Y = 50;

    public static final int OUTPUT_X = 134;

    public static final int OUTPUT_Y = 40;

    /** What the screen shows at the top right. */
    public enum Status {
        EMPTY,
        WRONG_TAB,
        NEEDS_TOP,
        NEEDS_GEL,
        OUTPUT_FULL,
        WORKING,
        DONE
    }

    private final ContainerLevelAccess access;

    private final SimpleContainer inputs = new SimpleContainer(2) {

        @Override
        public void setChanged() {
            super.setChanged();
            slotsChanged(this);
        }
    };

    private final SimpleContainer output = new SimpleContainer(1);

    /** [0] ticks done, [1] 1 once a job has just finished (DONE until the inputs change), [2] the tab. */
    private final ContainerData data;

    private long lastTick = Long.MIN_VALUE;

    public CryoStationMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, ContainerLevelAccess.NULL);
    }

    public CryoStationMenu(int containerId, Inventory inventory, ContainerLevelAccess access) {
        super(HumanCryotech.STATION_MENU.get(), containerId);
        this.access = access;
        this.data = new SimpleContainerData(3);

        addSlot(new Slot(inputs, TOP_SLOT, FRAME_X + TOP_X, TOP_Y) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return job().topAccepts(stack);
            }
        });
        addSlot(new Slot(inputs, BOTTOM_SLOT, FRAME_X + BOTTOM_X, BOTTOM_Y) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return job().bottomAccepts(stack);
            }

            /** On the Cryogel tab the bottom slot is not there at all, unless something was left in it. */
            @Override
            public boolean isActive() {
                return job().bottomUsed() || hasItem();
            }
        });
        addSlot(new Slot(output, 0, FRAME_X + OUTPUT_X, OUTPUT_Y) {

            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }
        });

        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, FRAME_X + 8 + column * 18, 84 + TOP + row * 18));
            }
        }

        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, FRAME_X + 8 + column * 18, 142 + TOP));
        }

        addDataSlots(data);
    }

    public CryoStationJob job() {
        return CryoStationJob.byIndex(data.get(2));
    }

    /** Ticks done so far on this job. */
    public int progress() {
        return data.get(0);
    }

    public boolean justFinished() {
        return data.get(1) == 1;
    }

    public ItemStack top() {
        return slots.get(TOP_SLOT).getItem();
    }

    public ItemStack bottom() {
        return slots.get(BOTTOM_SLOT).getItem();
    }

    /** Why it is (or is not) working. Read from the slots and the tab, so it is the same on both sides. */
    public Status status() {
        var job = job();
        var top = top();
        var bottom = bottom();

        if (top.isEmpty() && bottom.isEmpty()) {
            return justFinished() && !slots.get(OUTPUT_SLOT).getItem().isEmpty() ? Status.DONE : Status.EMPTY;
        }

        // Something left in from another tab.
        if ((!top.isEmpty() && !job.topAccepts(top)) || (!bottom.isEmpty() && !job.bottomAccepts(bottom))) {
            return Status.WRONG_TAB;
        }

        if (top.isEmpty()) {
            return Status.NEEDS_TOP;
        }

        if (job.needsGel(top) && bottom.isEmpty()) {
            return Status.NEEDS_GEL;
        }

        var result = job.result(top, bottom);

        if (result.isEmpty()) {
            return Status.WRONG_TAB;
        }

        if (!fits(result)) {
            return justFinished() ? Status.DONE : Status.OUTPUT_FULL;
        }

        return Status.WORKING;
    }

    /** {@return whether a result would fit in the output slot (empty, or the same thing with room)} */
    private boolean fits(ItemStack result) {
        var there = output.getItem(0);

        if (there.isEmpty()) {
            return true;
        }

        return ItemStack.isSameItemSameComponents(there, result) && there.getCount() + result.getCount() <= there.getMaxStackSize();
    }

    /** The tab buttons: 0, 1 and 2. Switching tab stops the job in hand; the items stay where they are. */
    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        if (id < 0 || id >= CryoStationJob.values().length) {
            return false;
        }

        if (data.get(2) != id) {
            data.set(2, id);
            data.set(0, 0);
            data.set(1, 0);
        }

        return true;
    }

    @Override
    public void broadcastChanges() {
        // Server side only: advance the job once per tick while the screen is open.
        if (access != ContainerLevelAccess.NULL) {
            access.execute((level, pos) -> {
                // broadcastChanges also runs after clicks; count it once per game tick so clicking never speeds a job
                // up.
                if (!level.isClientSide && level.getGameTime() != lastTick) {
                    lastTick = level.getGameTime();
                    tickJob();
                }
            });
        }
        super.broadcastChanges();
    }

    private void tickJob() {
        if (status() != Status.WORKING) {
            data.set(0, 0);
            return;
        }

        var job = job();
        data.set(1, 0);
        var done = data.get(0) + 1;

        if (done < job.ticks()) {
            data.set(0, done);
            return;
        }

        var top = inputs.getItem(TOP_SLOT);
        var bottom = inputs.getItem(BOTTOM_SLOT);
        var result = job.result(top, bottom);
        var there = output.getItem(0);

        if (there.isEmpty()) {
            output.setItem(0, result);
        } else {
            there.grow(result.getCount());
            output.setChanged();
        }

        if (job.needsGel(top)) {
            inputs.removeItem(BOTTOM_SLOT, 1);
        }

        inputs.removeItem(TOP_SLOT, 1);
        data.set(0, 0);
        data.set(1, 1);
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var original = stack.copy();
        var job = job();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (job.bottomAccepts(stack) && (!job.topAccepts(stack) || slots.get(TOP_SLOT).hasItem())) {
            if (!moveItemStackTo(stack, BOTTOM_SLOT, BOTTOM_SLOT + 1, false)) {
                return ItemStack.EMPTY;
            }
        } else if (job.topAccepts(stack)) {
            if (!moveItemStackTo(stack, TOP_SLOT, TOP_SLOT + 1, false)) {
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
    public void removed(@NotNull Player player) {
        super.removed(player);
        // Nothing stays in the station - everything goes back to the player, like the Geneticist Station.
        access.execute((level, pos) -> {
            clearContainer(player, inputs);
            clearContainer(player, output);
        });
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return stillValid(access, player, HumanCryotech.STATION.get());
    }
}
