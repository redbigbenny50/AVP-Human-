package com.human.common.gameplay.aquarium;

import net.minecraft.core.BlockPos;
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
 * The aquarium's menu: a decorations table and a fish table (fish shown as buckets) that scroll and grow with the tank,
 * above the player's inventory.
 * <p>
 * A view of the tank master's two lists: the first {@link #DECOR_MAX} indices are decorations, the next
 * {@link #FISH_MAX} fish. Slots past capacity are inactive; scrolling uses menu buttons, so it needs no packets.
 */
public class AquariumMenu extends AbstractContainerMenu {

    public static final int DECOR_MAX = 6 * AquariumFormation.MAX_LONG * AquariumFormation.MAX_SHORT;

    public static final int FISH_MAX = AquariumTankBlockEntity.MAX_FISH;

    public static final int COLUMNS = 8;

    public static final int DECOR_ROWS = 3;

    public static final int FISH_ROWS = 2;

    // Data: 0 decor capacity, 1 fish capacity, 2 decor scroll row, 3 fish scroll row, 4-6 tank size
    private final ContainerData data;

    private final Container container;

    private final BlockPos master;

    /** Client side: the contents arrive through slot sync, the numbers through data slots. */
    public AquariumMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(DECOR_MAX + FISH_MAX), new SimpleContainerData(7), BlockPos.ZERO);
    }

    /** Server side, for one tank. */
    public static AquariumMenu server(int id, Inventory inventory, AquariumTankBlockEntity tank) {
        var data = new ContainerData() {

            private int decorScroll, fishScroll;

            @Override
            public int get(int index) {
                return switch (index) {
                    case 0 -> tank.decorCapacity();
                    case 1 -> tank.fishCapacity();
                    case 2 -> decorScroll;
                    case 3 -> fishScroll;
                    case 4 -> tank.sizeX();
                    case 5 -> tank.sizeY();
                    case 6 -> tank.sizeZ();
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
                if (index == 2)
                    decorScroll = value;
                if (index == 3)
                    fishScroll = value;
            }

            @Override
            public int getCount() {
                return 7;
            }
        };
        return new AquariumMenu(id, inventory, new TankView(tank), data, tank.getBlockPos());
    }

    private AquariumMenu(int id, Inventory inventory, Container container, ContainerData data, BlockPos master) {
        super(com.human.common.registry.init.HumanAquarium.AQUARIUM_MENU.get(), id);
        this.container = container;
        this.data = data;
        this.master = master;
        addDataSlots(data);

        for (int r = 0; r < DECOR_ROWS; r++) {
            for (int c = 0; c < COLUMNS; c++) {
                addSlot(new TableSlot(container, false, r * COLUMNS + c, 9 + c * 18, 29 + r * 18));
            }
        }

        for (int r = 0; r < FISH_ROWS; r++) {
            for (int c = 0; c < COLUMNS; c++) {
                addSlot(new TableSlot(container, true, r * COLUMNS + c, 9 + c * 18, 97 + r * 18));
            }
        }

        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) {
                addSlot(new Slot(inventory, 9 + r * 9 + c, 8 + c * 18, 147 + r * 18));
            }
        }

        for (int c = 0; c < 9; c++) {
            addSlot(new Slot(inventory, c, 8 + c * 18, 205));
        }
    }

    public int decorCapacity() {
        return data.get(0);
    }

    public int fishCapacity() {
        return data.get(1);
    }

    public int decorScroll() {
        return data.get(2);
    }

    public int fishScroll() {
        return data.get(3);
    }

    public int sizeX() {
        return data.get(4);
    }

    public int sizeY() {
        return data.get(5);
    }

    public int sizeZ() {
        return data.get(6);
    }

    public int decorCount() {
        var n = 0;
        for (int i = 0; i < DECOR_MAX; i++)
            if (!container.getItem(i).isEmpty())
                n++;
        return n;
    }

    public int fishCount() {
        var n = 0;
        for (int i = 0; i < FISH_MAX; i++)
            if (!container.getItem(DECOR_MAX + i).isEmpty())
                n++;
        return n;
    }

    public static int maxScroll(int capacity, int rows) {
        return Math.max(0, (capacity + COLUMNS - 1) / COLUMNS - rows);
    }

    /** Buttons: 0/1 decorations up/down, 2/3 fish up/down, 1000+n decorations to row n, 2000+n fish to row n. */
    @Override
    public boolean clickMenuButton(@NotNull Player player, int id) {
        int decorMax = maxScroll(decorCapacity(), DECOR_ROWS), fishMax = maxScroll(fishCapacity(), FISH_ROWS);
        switch (id) {
            case 0 -> data.set(2, Math.max(0, decorScroll() - 1));
            case 1 -> data.set(2, Math.min(decorMax, decorScroll() + 1));
            case 2 -> data.set(3, Math.max(0, fishScroll() - 1));
            case 3 -> data.set(3, Math.min(fishMax, fishScroll() + 1));
            default -> {
                if (id >= 2000)
                    data.set(3, Math.max(0, Math.min(fishMax, id - 2000)));
                else if (id >= 1000)
                    data.set(2, Math.max(0, Math.min(decorMax, id - 1000)));
                else
                    return false;
            }
        }
        return true;
    }

    @Override
    public @NotNull ItemStack quickMoveStack(@NotNull Player player, int index) {
        var slot = slots.get(index);

        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }

        var stack = slot.getItem();
        var copy = stack.copy();
        int tableSlots = (DECOR_ROWS + FISH_ROWS) * COLUMNS;

        if (index < tableSlots) {
            // Table -> player inventory
            if (!moveItemStackTo(stack, tableSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
            slot.set(ItemStack.EMPTY);
        } else {
            // Inventory -> the first free place in the right table (one at a time: every tank slot holds one)
            var fish = AquariumCreatures.isFishBucket(stack);
            var allowed = fish
                ? AquariumCreatures.fits(stack, Math.max(sizeX(), sizeZ()))
                : stack.is(com.human.common.registry.tag.HumanItemTags.AQUARIUM_DECORATIONS);

            if (!allowed) {
                return ItemStack.EMPTY;
            }

            int base = fish ? DECOR_MAX : 0, cap = fish ? fishCapacity() : decorCapacity();

            for (int i = 0; i < cap; i++) {
                if (container.getItem(base + i).isEmpty()) {
                    container.setItem(base + i, stack.split(1));
                    slot.setChanged();
                    return ItemStack.EMPTY;
                }
            }

            return ItemStack.EMPTY;
        }

        return copy;
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return container.stillValid(player);
    }

    /** A table slot: follows its table's scroll row, holds one item, and only the right kind. */
    private class TableSlot extends Slot {

        private final boolean fish;

        private final int local;

        TableSlot(Container view, boolean fish, int local, int x, int y) {
            super(view, (fish ? DECOR_MAX : 0) + local, x, y);
            this.fish = fish;
            this.local = local;
        }

        int containerIndex() {
            return fish ? DECOR_MAX + fishScroll() * COLUMNS + local : decorScroll() * COLUMNS + local;
        }

        boolean inCapacity() {
            int row = fish ? fishScroll() : decorScroll();
            return row * COLUMNS + local < (fish ? fishCapacity() : decorCapacity());
        }

        @Override
        public @NotNull ItemStack getItem() {
            return inCapacity() ? container.getItem(containerIndex()) : ItemStack.EMPTY;
        }

        @Override
        public boolean hasItem() {
            return !getItem().isEmpty();
        }

        @Override
        public void set(@NotNull ItemStack stack) {
            if (inCapacity()) {
                container.setItem(containerIndex(), stack);
                setChanged();
            }
        }

        @Override
        public @NotNull ItemStack remove(int amount) {
            return inCapacity() ? container.removeItem(containerIndex(), amount) : ItemStack.EMPTY;
        }

        @Override
        public boolean mayPlace(@NotNull ItemStack stack) {
            if (!inCapacity()) {
                return false;
            }
            return fish
                ? AquariumCreatures.isFishBucket(stack) && AquariumCreatures.fits(stack, Math.max(sizeX(), sizeZ()))
                : stack.is(com.human.common.registry.tag.HumanItemTags.AQUARIUM_DECORATIONS);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public boolean isActive() {
            return inCapacity();
        }
    }

    /**
     * Server: the tank master's lists as one container. Index i of a table is the i-th item of its list; putting an
     * item into an empty place adds it to the list, taking one out removes it (the list closes up, the slots re-sync).
     */
    private static final class TankView implements Container {

        private final AquariumTankBlockEntity tank;

        TankView(AquariumTankBlockEntity tank) {
            this.tank = tank;
        }

        @Override
        public int getContainerSize() {
            return DECOR_MAX + FISH_MAX;
        }

        @Override
        public boolean isEmpty() {
            return tank.fishCount() == 0 && tank.decorCount() == 0;
        }

        @Override
        public @NotNull ItemStack getItem(int index) {
            if (index < DECOR_MAX)
                return index < tank.decorCount() ? tank.decor().get(index) : ItemStack.EMPTY;
            int f = index - DECOR_MAX;
            return f < tank.fishCount() ? tank.fish().get(f) : ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack removeItem(int index, int amount) {
            return amount > 0 ? removeItemNoUpdate(index) : ItemStack.EMPTY;
        }

        @Override
        public @NotNull ItemStack removeItemNoUpdate(int index) {
            return index < DECOR_MAX ? tank.removeDecorAt(index) : tank.removeFishAt(index - DECOR_MAX);
        }

        @Override
        public void setItem(int index, @NotNull ItemStack stack) {
            if (stack.isEmpty()) {
                removeItemNoUpdate(index);
                return;
            }

            if (index < DECOR_MAX) {
                if (index < tank.decorCount())
                    tank.removeDecorAt(index);
                if (tank.decorCount() < tank.decorCapacity())
                    tank.addDecor(stack.copyWithCount(1));
            } else {
                int f = index - DECOR_MAX;
                if (f < tank.fishCount())
                    tank.removeFishAt(f);
                if (tank.fishCount() < tank.fishCapacity() && tank.fits(stack))
                    tank.addFish(stack.copyWithCount(1));
            }
        }

        @Override
        public void setChanged() {
            tank.markUpdated();
        }

        @Override
        public boolean stillValid(@NotNull Player player) {
            // Still the tank's master too: when a block is added or broken while this is open, the contents move to the
            // new master, and anything put into this block afterwards would be stranded and later lost.
            return !tank.isRemoved() && tank.isMaster() && player.distanceToSqr(tank.getBlockPos().getCenter()) <= 64.0;
        }

        @Override
        public void clearContent() {}
    }
}
