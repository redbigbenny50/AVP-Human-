package com.human.common.gameplay.block.entity.workstation;

import com.human.common.gameplay.menu.workstation.ElectronicsWorkstationMenu;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The electronics workstation's storage: {@value #SIZE} slots of materials and components it builds from. Unpowered: no
 * tick, no draw. A save with a smaller storage loads into the first slots. Hoppers may fill it from any face but never
 * empty it; what it makes goes to the player through the result slot.
 */
public class ElectronicsWorkstationBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    /** Seven rows of eight: the screen shows it eight wide with its scrollbar in the ninth column. */
    public static final int SIZE = 56;

    private static final int[] ALL_SLOTS = new int[SIZE];

    static {
        for (var index = 0; index < SIZE; index++) {
            ALL_SLOTS[index] = index;
        }
    }

    private final NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);

    public ElectronicsWorkstationBlockEntity(BlockPos pos, BlockState state) {
        this(HumanBlockEntityTypes.ELECTRONICS_WORKSTATION.get(), pos, state);
    }

    /** For the Machinist's Workbench, which has the same storage and its own menu. */
    protected ElectronicsWorkstationBlockEntity(
        net.minecraft.world.level.block.entity.BlockEntityType<?> type,
        BlockPos pos,
        BlockState state
    ) {
        super(type, pos, state);
    }

    public NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction direction) {
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction direction) {
        return false;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (var stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }

        return true;
    }

    @Override
    public @NotNull ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public @NotNull ItemStack removeItem(int slot, int amount) {
        var removed = ContainerHelper.removeItem(items, slot, amount);

        if (!removed.isEmpty()) {
            setChanged();
        }

        return removed;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        items.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    public @NotNull Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory, @NotNull Player player) {
        return new ElectronicsWorkstationMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(tag, items, true, registries, itemsUnread);
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag itemsUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag, items, registries, itemsUnread);
    }

    // The workstation keeps its storage when broken, like the machines.
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);
        // Removed-mod entries ride along in the dropped item and come back when it is placed (UnreadItems.carry).
        com.blib.api.common.inventory.v1.UnreadItems.carry(components, java.util.Map.of("itemsUnread", itemsUnread));
        com.human.common.gameplay.storage.KeptContents.collect(components, this);
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.world.level.block.entity.BlockEntity.@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        com.blib.api.common.inventory.v1.UnreadItems.restore(
            input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
            "itemsUnread",
            itemsUnread
        );
        com.human.common.gameplay.storage.KeptContents.apply(input.get(net.minecraft.core.component.DataComponents.CONTAINER), this);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Items");
    }
}
