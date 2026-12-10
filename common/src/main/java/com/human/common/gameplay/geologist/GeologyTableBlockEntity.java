package com.human.common.gameplay.geologist;

import com.human.common.registry.init.HumanGeologist;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The Geology Table: unpowered, one input slot and six outputs (the ore's main drop first, then impurities, sieve finds
 * or geode contents). Hoppers and pipes insert from the top and sides and extract from the bottom. A job needs a
 * matching {@link GeologyRecipe} (highest {@code priority} wins); outputs that do not fit wait inside ({@code pending})
 * and block new jobs. An ore whose loot drops itself is refused and remembered, so it cannot be assayed repeatedly.
 */
public class GeologyTableBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {

    public static final int INPUT = 0;

    public static final int FIRST_OUTPUT = 1;

    public static final int OUTPUTS = 6;

    public static final int SLOTS = 1 + OUTPUTS;

    /** What the screen shows under the input: 0 nothing, 1 Assaying, 2 Sieving, 3 Cracking. */
    public static final int KIND_NONE = 0;

    public static final int KIND_ASSAY = 1;

    public static final int KIND_SIEVE = 2;

    public static final int KIND_CRACK = 3;

    private static final int[] INPUT_SLOTS = { INPUT };

    private static final int[] OUTPUT_SLOTS = { 1, 2, 3, 4, 5, 6 };

    /** Fortune III roll, minimum 2: never fewer than two of the ore's main drop. */
    private static final int MIN_MAIN = 2;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    /** Outputs that did not fit; emptied into the output slots before anything else happens. */
    private final List<ItemStack> pending = new ArrayList<>();

    private int progress;

    private int total;

    private int kind;

    /** The recipe for the item in the input slot, found again only when that item changes. */
    private @Nullable GeologyRecipe recipe;

    private @Nullable Item recipeFor;

    /**
     * Items whose loot drops the item itself - never assayed (see the class notes). Not saved: rebuilt on first try.
     */
    private final Set<Item> refused = new HashSet<>();

    private final ContainerData data = new ContainerData() {

        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> progress;
                case 1 -> total;
                case 2 -> kind;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> progress = value;
                case 1 -> total = value;
                case 2 -> kind = value;
                default -> {}
            }
        }

        @Override
        public int getCount() {
            return 3;
        }
    };

    public GeologyTableBlockEntity(BlockPos pos, BlockState state) {
        super(HumanGeologist.TABLE_BLOCK_ENTITY.get(), pos, state);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Ticking
    // ------------------------------------------------------------------------------------------------------------

    public void serverTick() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }

        // Left-overs first: no new job until the last one is all out.
        if (!pending.isEmpty()) {
            flushPending();
            if (!pending.isEmpty()) {
                return;
            }
        }

        var input = items.get(INPUT);
        var current = recipeFor(server, input);

        if (current == null) {
            if (progress != 0 || kind != KIND_NONE) {
                progress = 0;
                total = 0;
                kind = KIND_NONE;
                setChanged();
            }
            return;
        }

        kind = kindOf(current);
        total = current.getTime();
        progress++;

        if (progress >= total) {
            progress = 0;
            finish(server, current, input);
        }

        setChanged();
    }

    private void finish(ServerLevel server, GeologyRecipe current, ItemStack input) {
        var outputs = new ArrayList<ItemStack>();

        if (current.isAssay()) {
            var main = assayDrops(server, input);
            if (main == null) {
                // The ore drops itself: refuse it from now on, and leave it in the input.
                refused.add(input.getItem());
                recipe = null;
                recipeFor = null;
                return;
            }
            outputs.addAll(main);
        }

        outputs.addAll(current.rollExtras(server.getRandom()));
        input.shrink(1);
        if (input.isEmpty()) {
            items.set(INPUT, ItemStack.EMPTY);
        }

        for (var stack : outputs) {
            if (!stack.isEmpty()) {
                pending.add(stack);
            }
        }
        flushPending();
    }

    /**
     * The ore's own loot, as if mined with a Fortune III netherite pickaxe, with at least {@link #MIN_MAIN} of its main
     * drop. Null when the item is not a block, drops nothing, or drops itself.
     */
    private @Nullable List<ItemStack> assayDrops(ServerLevel server, ItemStack input) {
        if (!(input.getItem() instanceof BlockItem blockItem)) {
            return null;
        }

        var state = blockItem.getBlock().defaultBlockState();
        var tool = new ItemStack(Items.NETHERITE_PICKAXE);
        var fortune = server.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE);
        tool.enchant(fortune, 3);

        var drops = Block.getDrops(state, server, worldPosition, null, null, tool);
        var out = new ArrayList<ItemStack>();

        for (var drop : drops) {
            if (drop.isEmpty()) {
                continue;
            }
            if (drop.is(input.getItem())) {
                return null;
            }
            out.add(drop.copy());
        }

        if (out.isEmpty()) {
            return null;
        }

        // The main drop - the first one - is never fewer than two.
        var main = out.get(0);
        if (main.getCount() < MIN_MAIN) {
            main.setCount(Math.min(MIN_MAIN, main.getMaxStackSize()));
        }

        return out;
    }

    /** Moves as much of {@link #pending} into the output slots as fits, merging with what is already there. */
    private void flushPending() {
        var it = pending.iterator();

        while (it.hasNext()) {
            var stack = it.next();

            for (int slot = FIRST_OUTPUT; slot < SLOTS && !stack.isEmpty(); slot++) {
                var there = items.get(slot);
                if (there.isEmpty()) {
                    items.set(slot, stack.copy());
                    stack.setCount(0);
                } else if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize()) {
                    var moved = Math.min(stack.getCount(), there.getMaxStackSize() - there.getCount());
                    there.grow(moved);
                    stack.shrink(moved);
                }
            }

            if (stack.isEmpty()) {
                it.remove();
            }
        }

        setChanged();
    }

    private @Nullable GeologyRecipe recipeFor(ServerLevel server, ItemStack input) {
        if (input.isEmpty() || refused.contains(input.getItem())) {
            recipe = null;
            recipeFor = null;
            return null;
        }

        if (recipeFor != input.getItem()) {
            recipeFor = input.getItem();
            recipe = findRecipe(server, input);
            progress = 0;
        }

        return recipe;
    }

    /** The highest-priority geology recipe that takes this item, or null. */
    public static @Nullable GeologyRecipe findRecipe(net.minecraft.world.level.Level level, ItemStack input) {
        if (input.isEmpty()) {
            return null;
        }

        GeologyRecipe best = null;
        var recipeInput = new SingleRecipeInput(input);

        for (var holder : level.getRecipeManager().getAllRecipesFor(HumanGeologist.GEOLOGY_TYPE.get())) {
            var candidate = holder.value();
            if (candidate.matches(recipeInput, level) && (best == null || candidate.getPriority() > best.getPriority())) {
                best = candidate;
            }
        }

        return best;
    }

    private static int kindOf(GeologyRecipe recipe) {
        return switch (recipe.getKind()) {
            case GeologyRecipe.SIEVE -> KIND_SIEVE;
            case GeologyRecipe.CRACK -> KIND_CRACK;
            default -> KIND_ASSAY;
        };
    }

    /** Everything the table holds, for dropping when it is broken: its slots and anything still waiting. */
    public List<ItemStack> allContents() {
        var all = new ArrayList<ItemStack>();
        for (var stack : items) {
            if (!stack.isEmpty()) {
                all.add(stack);
            }
        }
        all.addAll(pending);
        return all;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Container
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public int getContainerSize() {
        return SLOTS;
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
        var taken = ContainerHelper.removeItem(items, slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public @NotNull ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, @NotNull ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(@NotNull Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
            && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public void clearContent() {
        items.clear();
        pending.clear();
    }

    /** Only the input slot takes items, and only what the table can work. */
    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return slot == INPUT && level != null && !refused.contains(stack.getItem()) && findRecipe(level, stack) != null;
    }

    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return side == Direction.DOWN ? OUTPUT_SLOTS : INPUT_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction side) {
        return side == Direction.DOWN && slot >= FIRST_OUTPUT;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Menu
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public @NotNull Component getDisplayName() {
        return Component.translatable("block.avp_human.geology_table");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, @NotNull Inventory inventory, @NotNull Player player) {
        return new GeologyTableMenu(id, inventory, this, data);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Saving
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(tag, items, true, registries, itemsUnread);
        tag.putInt("Progress", progress);

        if (!pending.isEmpty() || !pendingUnread.isEmpty()) {
            var list = new ListTag();
            for (var stack : pending) {
                if (!stack.isEmpty()) {
                    list.add(stack.save(registries));
                }
            }
            // Outputs whose mod is not installed, written back as saved.
            for (var kept : pendingUnread) {
                list.add(kept.copy());
            }
            tag.put("Pending", list);
        }
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag itemsUnread = new net.minecraft.nbt.ListTag();

    /** Pending outputs whose mod is not installed: skipped on load, they were dropped at the next save. */
    private final net.minecraft.nbt.ListTag pendingUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag, items, registries, itemsUnread);
        progress = tag.getInt("Progress");
        pending.clear();

        pendingUnread.clear();

        var list = tag.getList("Pending", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var parsed = ItemStack.parse(registries, list.getCompound(i));

            if (parsed.isPresent()) {
                pending.add(parsed.get());
            } else {
                pendingUnread.add(list.getCompound(i).copy());
            }
        }
    }
}
