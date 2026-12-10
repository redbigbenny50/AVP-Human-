package com.human.common.gameplay.block.entity.machine;

import com.human.common.gameplay.block.entity.power.PowerConsumerBlockEntity;
import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.fluid.FluidContent;
import com.human.common.gameplay.fluid.FluidEndpoint;
import com.human.common.gameplay.machine.ElectricMachineKind;
import com.human.common.gameplay.machine.MachineFluidItems;
import com.human.common.gameplay.machine.MachinePriority;
import com.human.common.gameplay.machine.MachineState;
import com.human.common.gameplay.menu.machine.ElectricMachineMenu;
import com.human.common.gameplay.power.PowerSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/**
 * A tier-1 electric machine; {@link ElectricMachineKind} says which and
 * {@link com.human.common.gameplay.machine.MachineLogic} holds what each does. Draws power only on ticks where a job
 * can progress; a tick without power just waits. Power enters at {@link ElectricMachineKind#powerSide}.
 * <p>
 * The WORKING light holds for {@value #WORKING_GRACE_TICKS} ticks after a job, so a steady feed is one block-state
 * change rather than one per item (each change remeshes the chunk for watching clients).
 */
public class ElectricMachineBlockEntity extends PowerConsumerBlockEntity implements WorldlyContainer, MenuProvider, FluidEndpoint {

    public static final int SLOT_INPUT = 0;

    /** The first output slot. The furnace types have one output; the grinder nine (slots 1-9). */
    public static final int SLOT_OUTPUT = 1;

    public static final int FIRST_OUTPUT = SLOT_OUTPUT;

    public static final int FILTER_SIZE = 4;

    /** Menu data indices. */
    public static final int DATA_PROGRESS = 0;

    public static final int DATA_TOTAL = 1;

    public static final int DATA_STATUS = 2;

    public static final int DATA_PRIORITY = 3;

    /** The tank's fluid as its registry id (the fluid registry is synced, so the ids agree), or -1 when empty. */
    public static final int DATA_FLUID = 4;

    /** Menu data travels as a short, so tanks must stay under 32,767 mB. See {@link ElectricMachineKind.Tank}. */
    public static final int DATA_FLUID_AMOUNT = 5;

    public static final int DATA_FLAGS = 6;

    /** The redstone mode, as {@link com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode#ordinal()}. */
    public static final int DATA_REDSTONE = 7;

    /**
     * The item port modes: six faces packed two bits each
     * ({@link com.human.common.gameplay.machine.MachinePorts#pack}).
     */
    public static final int DATA_PORTS_ITEMS = 8;

    /** The fluid port modes, packed the same way. */
    public static final int DATA_PORTS_FLUIDS = 9;

    public static final int DATA_COUNT = 10;

    /** Every machine has four upgrade slots, one card each. */
    public static final int UPGRADE_SLOTS = com.human.common.gameplay.power.upgrade.UpgradeCard.SLOTS;

    /** {@link #DATA_FLAGS}: the press keeps its item output. */
    public static final int FLAG_KEEP_ITEMS = 1;

    /** {@link #DATA_FLAGS}: the press keeps its fluid output. */
    public static final int FLAG_KEEP_FLUID = 2;

    public static final int STATUS_DISABLED = 0;

    public static final int STATUS_NO_POWER = 1;

    public static final int STATUS_IDLE = 2;

    public static final int STATUS_WORKING = 3;

    private static final int WORKING_GRACE_TICKS = 20;

    private static final int SUPPLY_CHECK_INTERVAL_TICKS = 20;

    private static final int[] SLOTS_NONE = {};

    private static final String NBT_PROGRESS = "progress";

    private static final String NBT_TOTAL = "total";

    private static final String NBT_ENABLED = "enabled";

    private static final String NBT_PRIORITY = "priority";

    private static final String NBT_XP = "storedXp";

    private static final String NBT_FILTER = "filter";

    /** The old single hub-chip slot - read only, to move a saved chip into the upgrade slots. */
    private static final String NBT_HUB = "hub";

    private static final String NBT_UPGRADES = "upgrades";

    private static final String NBT_REDSTONE = "redstone";

    private static final String NBT_PORTS_ITEMS = "portsItems";

    private static final String NBT_PORTS_FLUIDS = "portsFluids";

    private static final String NBT_FLUID = "fluid";

    private static final String NBT_FLUID_AMOUNT = "fluidAmount";

    /** A saved liquid whose mod is not installed, kept until the tank is used (see UnreadFluid). */
    private @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag unreadFluid;

    /** Saved filter entries for items whose mod is not installed: kept and written back, never shown. */
    private final net.minecraft.nbt.ListTag filterUnread = new net.minecraft.nbt.ListTag();

    private static final String NBT_KEEP_ITEMS = "keepItems";

    private static final String NBT_KEEP_FLUID = "keepFluid";

    /**
     * Set by the client entry point: common code must never name a client class (that breaks datagen and dedicated
     * servers), so the client tick is handed in from outside.
     */
    public static Consumer<ElectricMachineBlockEntity> clientTicker = blockEntity -> {};

    private final ElectricMachineKind kind;

    private final NonNullList<ItemStack> items;

    /** What this machine actually does - see {@link com.human.common.gameplay.machine.MachineLogic}. */
    private final com.human.common.gameplay.machine.MachineLogic logic;

    /** The output slot indexes, for automation. */
    private final int[] slotsOut;

    /** The input slot and every output - for a BOTH side. Built once; getSlotsForFace never allocates. */
    private final int[] slotsBoth;

    /** Every input slot: the ordinary one, then the Uranium Processor's three extra chambers. Built once. */
    private final int[] slotsIn;

    /** Per relative face. Defaults are the machine's old fixed layout. */
    private final com.human.common.gameplay.machine.MachinePorts.Mode[] itemPorts =
        new com.human.common.gameplay.machine.MachinePorts.Mode[com.human.common.gameplay.machine.MachinePorts.FACES];

    private final com.human.common.gameplay.machine.MachinePorts.Mode[] fluidPorts =
        new com.human.common.gameplay.machine.MachinePorts.Mode[com.human.common.gameplay.machine.MachinePorts.FACES];

    private final SimpleContainer filter = new SimpleContainer(FILTER_SIZE) {

        @Override
        public void setChanged() {
            super.setChanged();
            ElectricMachineBlockEntity.this.setChanged();
        }
    };

    private int progress;

    private int total;

    private boolean enabled = true;

    private MachinePriority priority = MachinePriority.DEFAULT;

    /**
     * Four upgrade slots, one card each: speed and efficiency (stacking), the hub chip (binds the machine to a fuse
     * panel) and the redstone card. Rules in {@link com.human.common.gameplay.machine.MachineUpgrades}.
     */
    private final SimpleContainer upgrades = new SimpleContainer(UPGRADE_SLOTS) {

        @Override
        public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
            return com.human.common.gameplay.machine.MachineUpgrades.mayPlace(this, slot, stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            recountUpgrades();
            ElectricMachineBlockEntity.this.setChanged();
        }
    };

    private float storedXp;

    /** The machine's tank - always EMPTY for a kind without one. */
    private FluidContent fluid = FluidContent.EMPTY;

    /** The press's two keep-output switches. Both on by default, so nothing is thrown away until switched off. */
    private boolean keepItemOutput = true;

    private boolean keepFluidOutput = true;

    /**
     * The cards, counted whenever the upgrade slots change (and on load), so ticks read these instead of walking the
     * slots.
     */
    private double cachedDrawMultiplier = 1.0;

    private double cachedSpeed = 1.0;

    private boolean cachedHub;

    private boolean cachedRedstone;

    private void recountUpgrades() {
        cachedDrawMultiplier = com.human.common.gameplay.machine.MachineUpgrades.drawMultiplier(upgrades);
        cachedSpeed = com.human.common.gameplay.power.upgrade.UpgradeCard.speedMultiplier(
            com.human.common.gameplay.machine.MachineUpgrades.count(upgrades, com.human.common.gameplay.power.upgrade.UpgradeCard.SPEED)
        );
        cachedHub = com.human.common.gameplay.machine.MachineUpgrades.hasHub(upgrades);
        cachedRedstone = com.human.common.gameplay.machine.MachineUpgrades.hasRedstone(upgrades);
    }

    /** A recipe's time after speed cards: never below one tick. */
    private int effectiveTicks(int recipeTicks) {
        return recipeTicks <= 0 ? recipeTicks : Math.max(1, (int) Math.ceil(recipeTicks / cachedSpeed));
    }

    /** Only consulted while a redstone card is fitted. */
    private com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode redstoneMode =
        com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode.IGNORE;

    private boolean wantsPower;

    private long lastWorkTick = Long.MIN_VALUE / 2;

    private boolean gridHasSupply;

    private int supplyTimer;

    private int status = STATUS_NO_POWER;

    /** Client only: the tick this machine was last seen to start working - its animation clock. */
    public long clientWorkStart;

    /** Client only: whether the client has already seen the current working spell begin. */
    public boolean clientWorking;

    /** Client only: the looping working sound, typed as Object so common code never names a client class. */
    public @Nullable Object clientSound;

    private final ContainerData data = new ContainerData() {

        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                // The bolt fills over the time the machine will actually take - shorter with speed cards.
                case DATA_TOTAL -> effectiveTicks(total);
                case DATA_STATUS -> status;
                case DATA_PRIORITY -> priority.ordinal();
                case DATA_FLUID -> fluid.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(fluid.fluid());
                case DATA_FLUID_AMOUNT -> fluid.amount();
                case DATA_FLAGS -> (keepItemOutput ? FLAG_KEEP_ITEMS : 0) | (keepFluidOutput ? FLAG_KEEP_FLUID : 0);
                case DATA_REDSTONE -> redstoneMode.ordinal();
                case DATA_PORTS_ITEMS -> com.human.common.gameplay.machine.MachinePorts.pack(itemPorts);
                case DATA_PORTS_FLUIDS -> com.human.common.gameplay.machine.MachinePorts.pack(fluidPorts);
                // A machine's own values follow the shared ones (the distributor's chamber, mode...).
                default -> index >= DATA_COUNT ? extraData(index - DATA_COUNT) : 0;
            };
        }

        @Override
        public void set(int index, int value) {
            // Server-authoritative: the menu only ever reads these.
        }

        @Override
        public int getCount() {
            return DATA_COUNT + kind.extraDataCount();
        }
    };

    public ElectricMachineBlockEntity(ElectricMachineKind kind, BlockPos pos, BlockState state) {
        super(kind.blockEntityType().get(), pos, state);
        this.kind = kind;
        this.items = NonNullList.withSize(kind.layout().slotCount(), ItemStack.EMPTY);
        this.logic = kind.createLogic();
        this.slotsOut = new int[kind.layout().outputs().length];

        for (var index = 0; index < slotsOut.length; index++) {
            slotsOut[index] = FIRST_OUTPUT + index;
        }

        var layout = kind.layout();
        this.slotsIn = new int[layout.inputCount()];
        this.slotsIn[0] = SLOT_INPUT;

        for (var extra = 1; extra < slotsIn.length; extra++) {
            slotsIn[extra] = layout.firstExtraInput() + extra - 1;
        }

        this.slotsBoth = new int[slotsIn.length + slotsOut.length];
        System.arraycopy(slotsIn, 0, slotsBoth, 0, slotsIn.length);
        System.arraycopy(slotsOut, 0, slotsBoth, slotsIn.length, slotsOut.length);
        resetPorts();
    }

    public ElectricMachineKind getKind() {
        return kind;
    }

    /**
     * A machine's own menu value number {@code index} (0-based, after the shared ones) - for a kind whose
     * {@link ElectricMachineKind#extraDataCount()} is above 0. Server side only.
     */
    protected int extraData(int index) {
        return 0;
    }

    /**
     * A menu button the shared menu does not know - a machine's own control (the distributor's mode buttons). Server
     * side.
     *
     * @return whether the id was this machine's
     */
    public boolean handleMenuButton(Player player, int id) {
        return false;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Power
    // ------------------------------------------------------------------------------------------------------------

    /** Power comes in from the back; the vaporizer's from its underside. */
    @Override
    public boolean canConnectOn(Direction direction) {
        return direction == kind.powerSide(facing());
    }

    @Override
    public long getRequestedPower() {
        return wantsPower ? getDrawPerTick() : 0L;
    }

    /**
     * What this machine draws while working, after its cards (speed 1.5x per card at +5% energy per item, efficiency
     * -25% per card). The grid and the wiring tool read this.
     */
    public long getDrawPerTick() {
        // The current job may cost more than a normal one (a raw ore block in the industrial furnace).
        double jobMultiplier = level == null ? 1.0D : logic.drawMultiplier(this, level);
        return Math.max(1L, Math.round(kind.powerPerTick() * cachedDrawMultiplier * jobMultiplier));
    }

    @Override
    public int getPowerPriority() {
        return priority.band();
    }

    @Override
    public void serverTick(Level level, BlockPos blockPos, BlockState blockState) {
        // Buckets and canisters move fluid whether or not there is power - they are the player's hand, not the machine.
        serviceContainers(level);

        // Decide what to ask for BEFORE spending last tick's delivery, so the grid - which ticks after block entities -
        // sees this tick's answer.
        wantsPower = enabled && redstoneAllows(level, blockPos) && logic.work(this, level) > 0;

        super.serverTick(level, blockPos, blockState);

        updateState(level, blockPos, blockState);

        if (kind.syncsFluidToClients()) {
            syncFluidToClients(level, blockPos, getBlockState());
        }
    }

    @Override
    public void poweredTick(Level level, BlockPos blockPos, BlockState blockState) {
        // Re-checked: the input may have been pulled out between the grid paying and this tick running.
        var needed = enabled && redstoneAllows(level, blockPos) ? logic.work(this, level) : 0;

        if (needed <= 0) {
            return;
        }

        total = needed;
        progress++;
        lastWorkTick = level.getGameTime();

        // Speed cards shorten the job; taking one out mid-job simply finishes it a little later.
        if (progress >= effectiveTicks(total)) {
            progress = 0;
            logic.finish(this, level);
        }

        setChanged();
    }

    @Override
    public void unpoweredTick(Level level, BlockPos blockPos, BlockState blockState) {
        // Nothing to do any more: drop the half-finished progress, as a vanilla furnace does when emptied.
        if (progress > 0 && logic.work(this, level) <= 0) {
            progress = 0;
            setChanged();
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // For the machine logic
    // ------------------------------------------------------------------------------------------------------------

    /** The input stack - live, so the logic can shrink it. */
    public ItemStack getInput() {
        return items.get(SLOT_INPUT);
    }

    /** How many input slots this machine has: one, or four for the Uranium Processor's chambers. */
    public int getInputCount() {
        return slotsIn.length;
    }

    /** One input slot's stack, live - {@code index} 0 is the ordinary input. */
    public ItemStack getInput(int index) {
        return items.get(slotsIn[index]);
    }

    /** Whether a container slot is one of the inputs. */
    public boolean isInputSlot(int slot) {
        for (var input : slotsIn) {
            if (input == slot) {
                return true;
            }
        }

        return false;
    }

    /**
     * With several input chambers, every chamber holds the same item: an item may go in only when every other input is
     * empty or holds exactly it. A machine with one input always answers yes.
     */
    public boolean matchesOtherInputs(int slot, ItemStack stack) {
        if (slotsIn.length == 1) {
            return true;
        }

        for (var other : slotsIn) {
            var held = items.get(other);

            if (other != slot && !held.isEmpty() && !ItemStack.isSameItemSameComponents(held, stack)) {
                return false;
            }
        }

        return true;
    }

    /**
     * With several input chambers, automation fills them evenly: a chamber refuses an item while another that could
     * take it holds fewer, so hoppers and pipes go round them. A machine with one input always answers yes.
     */
    private boolean isLeastFilledInput(int slot, ItemStack stack) {
        if (slotsIn.length == 1) {
            return true;
        }

        var count = items.get(slot).getCount();

        for (var other : slotsIn) {
            if (other == slot) {
                continue;
            }

            var held = items.get(other);
            var couldTake = held.isEmpty() || ItemStack.isSameItemSameComponents(held, stack) && held.getCount() < held.getMaxStackSize();

            if (couldTake && held.getCount() < count) {
                return false;
            }
        }

        return true;
    }

    /**
     * Whether ALL these stacks fit in the output slots together - each merged into matching stacks first, then empty
     * slots. Simulated on copies; nothing changes.
     */
    public boolean canInsertOutputs(java.util.List<ItemStack> stacks) {
        var simulated = new ItemStack[slotsOut.length];

        for (var index = 0; index < slotsOut.length; index++) {
            simulated[index] = items.get(slotsOut[index]).copy();
        }

        for (var stack : stacks) {
            if (!stack.isEmpty() && !place(simulated, stack.copy())) {
                return false;
            }
        }

        return true;
    }

    /** Puts these stacks into the output slots. Call only after {@link #canInsertOutputs} said they fit. */
    public void insertOutputs(java.util.List<ItemStack> stacks) {
        var live = new ItemStack[slotsOut.length];

        for (var index = 0; index < slotsOut.length; index++) {
            live[index] = items.get(slotsOut[index]);
        }

        for (var stack : stacks) {
            if (!stack.isEmpty()) {
                place(live, stack.copy());
            }
        }

        for (var index = 0; index < slotsOut.length; index++) {
            items.set(slotsOut[index], live[index]);
        }
    }

    /**
     * Merges into matching stacks, then fills empty slots.
     *
     * @return whether it all fit
     */
    private boolean place(ItemStack[] slots, ItemStack stack) {
        for (var slot : slots) {
            if (stack.isEmpty()) {
                return true;
            }

            if (!slot.isEmpty() && ItemStack.isSameItemSameComponents(slot, stack)) {
                var room = Math.min(slot.getMaxStackSize(), getMaxStackSize()) - slot.getCount();
                var moved = Math.min(room, stack.getCount());

                if (moved > 0) {
                    slot.grow(moved);
                    stack.shrink(moved);
                }
            }
        }

        for (var index = 0; index < slots.length && !stack.isEmpty(); index++) {
            if (slots[index].isEmpty()) {
                var moved = Math.min(stack.getCount(), Math.min(stack.getMaxStackSize(), getMaxStackSize()));

                slots[index] = stack.split(moved);
            }
        }

        return stack.isEmpty();
    }

    /** Experience earned by a job, paid out to whoever takes the output (the furnace types). */
    public void addExperience(float experience) {
        storedXp += experience;
    }

    /** Output slots only - the fill slot, which follows them, is not an output. */
    public boolean isOutputSlot(int slot) {
        return slot >= FIRST_OUTPUT && slot < FIRST_OUTPUT + slotsOut.length;
    }

    public boolean isFillSlot(int slot) {
        return kind.layout().hasFillSlot() && slot == kind.layout().fillSlot();
    }

    // ------------------------------------------------------------------------------------------------------------
    // The tank - for the machine logic
    // ------------------------------------------------------------------------------------------------------------

    public FluidContent getFluid() {
        return fluid;
    }

    /** Millibuckets of this fluid that still fit - 0 when the tank holds another fluid, or the machine has no tank. */
    public int fluidRoom(Fluid other) {
        var tank = kind.tank();

        if (tank == null || !fluid.accepts(other)) {
            return 0;
        }

        return Math.max(0, tank.capacity() - fluid.amount());
    }

    // ------------------------------------------------------------------------------------------------------------
    // Telling nearby clients what is in the tank - the vaporizer only (its model shows the liquid)
    // ------------------------------------------------------------------------------------------------------------

    private static final String NBT_CLIENT_SYNC = "clientFluidSync";

    /** How often, at most, a changed tank is sent to the clients watching: twice a second. */
    private static final int CLIENT_FLUID_SYNC_TICKS = 10;

    private boolean clientFluidDirty;

    private void markFluidForClients() {
        if (kind.syncsFluidToClients()) {
            clientFluidDirty = true;
        }
    }

    /** Server side, from the tick: at most twice a second, and only when the tank actually changed. */
    private void syncFluidToClients(Level level, BlockPos blockPos, BlockState blockState) {
        if (clientFluidDirty && level.getGameTime() % CLIENT_FLUID_SYNC_TICKS == 0) {
            clientFluidDirty = false;
            level.sendBlockUpdated(blockPos, blockState, blockState, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * What a client is sent about this machine: nothing for most, the tank alone for the vaporizer - marked, so
     * {@link #loadAdditional} reads only that and never clears the client copy's other state.
     */
    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        var tag = super.getUpdateTag(registries);

        if (kind.syncsFluidToClients()) {
            tag.putBoolean(NBT_CLIENT_SYNC, true);

            if (!fluid.isEmpty()) {
                tag.putString(NBT_FLUID, BuiltInRegistries.FLUID.getKey(fluid.fluid()).toString());
                tag.putInt(NBT_FLUID_AMOUNT, fluid.amount());
            }
        }

        return tag;
    }

    @Override
    public @Nullable net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return kind.syncsFluidToClients() ? net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this) : null;
    }

    /**
     * Puts fluid in, clamped to the tank. The machine's own production and intake - pipes go through {@link #insert}.
     */
    public void addFluid(Fluid added, int amount) {
        var moved = Math.min(amount, fluidRoom(added));

        if (moved > 0) {
            fluid = FluidContent.of(added, fluid.amount() + moved);
            markFluidForClients();
            setChanged();
        }
    }

    /** Takes fluid out - what a recipe uses. */
    public void removeFluid(int amount) {
        if (amount > 0 && !fluid.isEmpty()) {
            fluid = fluid.withAmount(fluid.amount() - amount);
            markFluidForClients();
            setChanged();
        }
    }

    public boolean keepsItemOutput() {
        return keepItemOutput;
    }

    public boolean keepsFluidOutput() {
        return keepFluidOutput;
    }

    public void toggleKeepItemOutput() {
        if (kind.hasDiscardSwitches()) {
            keepItemOutput = !keepItemOutput;
            setChanged();
        }
    }

    public void toggleKeepFluidOutput() {
        if (kind.hasDiscardSwitches()) {
            keepFluidOutput = !keepFluidOutput;
            setChanged();
        }
    }

    /**
     * The fill slot (output tanks) and the freezer's poured-in containers (input tanks). Runs every tick but costs a
     * slot read when there is nothing to do.
     */
    private void serviceContainers(Level level) {
        var tank = kind.tank();

        if (tank == null) {
            return;
        }

        if (tank.output()) {
            if (!kind.layout().hasFillSlot() || fluid.isEmpty()) {
                return;
            }

            var slot = kind.layout().fillSlot();
            var stack = items.get(slot);

            if (stack.getCount() != 1 || !MachineFluidItems.isFillable(stack)) {
                return;
            }

            var result = MachineFluidItems.fill(stack, fluid);

            if (!result.isNone()) {
                items.set(slot, result.container());
                removeFluid(result.moved());
            }

            return;
        }

        var input = getInput();
        var held = MachineFluidItems.contained(input);

        if (held.isEmpty() || input.getCount() != 1 || !logic.acceptsFluid(this, level, held.fluid())) {
            return;
        }

        var result = MachineFluidItems.drain(input, held.fluid(), fluidRoom(held.fluid()));

        if (result.isNone()) {
            return;
        }

        var emptied = MachineFluidItems.isEmptied(result.container());

        // A full container is not poured until the output has room for the empty one, so an empty bucket is never
        // destroyed or left blocking the input.
        if (emptied && !canInsertOutputs(List.of(result.container()))) {
            return;
        }

        addFluid(held.fluid(), result.moved());

        if (emptied) {
            items.set(SLOT_INPUT, ItemStack.EMPTY);
            insertOutputs(List.of(result.container()));
        } else {
            items.set(SLOT_INPUT, result.container());
        }

        setChanged();
    }

    // ------------------------------------------------------------------------------------------------------------
    // FluidEndpoint - pipes and containers from outside
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public FluidContent getContent() {
        return fluid;
    }

    @Override
    public int getCapacity() {
        var tank = kind.tank();

        return tank == null ? 0 : tank.capacity();
    }

    /** Only an INPUT tank takes fluid from outside, and only a fluid it has a recipe for. */
    @Override
    public int insert(Fluid inserted, int maxAmount, boolean simulate) {
        var tank = kind.tank();

        if (tank == null || tank.output() || level == null || maxAmount <= 0) {
            return 0;
        }

        var source = FluidContent.sourceOf(inserted);

        if (!logic.acceptsFluid(this, level, source)) {
            return 0;
        }

        var moved = Math.min(maxAmount, fluidRoom(source));

        if (!simulate && moved > 0) {
            addFluid(source, moved);
        }

        return moved;
    }

    /** Only an OUTPUT tank gives fluid out. */
    @Override
    public int extract(@Nullable Fluid wanted, int maxAmount, boolean simulate) {
        var tank = kind.tank();

        if (tank == null || !tank.output() || fluid.isEmpty() || maxAmount <= 0) {
            return 0;
        }

        if (wanted != null && !fluid.fluid().isSame(wanted)) {
            return 0;
        }

        var moved = Math.min(maxAmount, fluid.amount());

        if (!simulate) {
            removeFluid(moved);
        }

        return moved;
    }

    @Override
    public void setContentSilently(FluidContent content) {
        fluid = content;
        markFluidForClients();
    }

    @Override
    public void notifyContentChanged() {
        setChanged();
    }

    /** The freezer takes liquid in on its left side. */
    @Override
    public boolean canFill(@Nullable Direction side) {
        var tank = kind.tank();

        return tank != null && !tank.output() && (side == null || fluidPorts[faceOf(side)].allowsIn());
    }

    /** The press and hydrator export liquid from the bottom. */
    @Override
    public boolean canDrain(@Nullable Direction side) {
        var tank = kind.tank();

        return tank != null && tank.output() && (side == null || fluidPorts[faceOf(side)].allowsOut());
    }

    private void updateState(Level level, BlockPos blockPos, BlockState blockState) {
        MachineState target;

        if (!enabled) {
            target = MachineState.OFF;
            status = STATUS_DISABLED;
        } else if (level.getGameTime() - lastWorkTick <= WORKING_GRACE_TICKS) {
            target = MachineState.WORKING;
            status = STATUS_WORKING;
        } else {
            // Once a second, from numbers the grid already measured - never a fresh poll of every producer.
            if (--supplyTimer <= 0) {
                supplyTimer = SUPPLY_CHECK_INTERVAL_TICKS;

                // A machine on a fuse panel is fed by the panel's grid, not by any cable it may touch.
                var source = getFusePanel() != null ? getFusePanel() : blockPos;
                var grid = level instanceof ServerLevel serverLevel ? PowerSystem.get(serverLevel).gridAt(source) : null;

                gridHasSupply = grid != null && grid.hasSupply();
            }

            target = gridHasSupply ? MachineState.ON : MachineState.OFF;
            status = gridHasSupply ? STATUS_IDLE : STATUS_NO_POWER;
        }

        if (blockState.hasProperty(ElectricMachineBlock.STATE) && blockState.getValue(ElectricMachineBlock.STATE) != target) {
            // UPDATE_CLIENTS only: the look changes, nothing a neighbour depends on does. Same block, so this block
            // entity is kept and the grid is untouched.
            level.setBlock(blockPos, blockState.setValue(ElectricMachineBlock.STATE, target), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Settings
    // ------------------------------------------------------------------------------------------------------------

    public boolean isEnabled() {
        return enabled;
    }

    /** The wiring tool's switch. Machines are active when placed. */
    public void setEnabled(boolean enabled) {
        if (this.enabled == enabled) {
            return;
        }

        this.enabled = enabled;
        wantsPower = false;
        setChanged();

        if (level != null && !level.isClientSide) {
            updateState(level, worldPosition, getBlockState());
        }
    }

    public MachinePriority getPriority() {
        return priority;
    }

    /** The priority pop-up picks a value directly. */
    public void setPriority(MachinePriority priority) {
        if (this.priority != priority) {
            this.priority = priority;
            setChanged();
        }
    }

    public void setRedstoneMode(com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode mode) {
        if (redstoneMode != mode) {
            redstoneMode = mode;
            setChanged();
        }
    }

    public void cyclePriority() {
        priority = priority.next();
        setChanged();
    }

    public int getStatus() {
        return status;
    }

    public Container getFilter() {
        return filter;
    }

    public SimpleContainer getUpgrades() {
        return upgrades;
    }

    /** A machine binds to a fuse panel only with a hub chip in any upgrade slot. */
    @Override
    public boolean canBindToFusePanel() {
        return cachedHub;
    }

    public com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode getRedstoneMode() {
        return redstoneMode;
    }

    public void cycleRedstoneMode() {
        redstoneMode = redstoneMode.next();
        setChanged();
    }

    /** Without a redstone card the signal is ignored, whatever the mode says. */
    private boolean redstoneAllows(Level level, BlockPos pos) {
        return !cachedRedstone || redstoneMode.allows(level.hasNeighborSignal(pos));
    }

    public ContainerData getData() {
        return data;
    }

    /** An empty filter lets anything through; otherwise only the listed items. Hand insertion ignores the filter. */
    public boolean filterAllows(ItemStack stack) {
        var any = false;

        for (var index = 0; index < filter.getContainerSize(); index++) {
            var entry = filter.getItem(index);

            if (entry.isEmpty()) {
                continue;
            }

            any = true;

            if (ItemStack.isSameItem(entry, stack)) {
                return true;
            }
        }

        return !any;
    }

    public boolean hasRecipeFor(ItemStack stack) {
        return level != null && logic.accepts(this, level, stack);
    }

    /** Pays out the experience banked by everything cooked since the output was last emptied. */
    public void awardExperience(ServerPlayer player) {
        dropExperience(player.serverLevel(), player.position());
    }

    public void dropExperience(ServerLevel level, Vec3 position) {
        // Vanilla's rounding: the whole part always, the fraction as a chance.
        var whole = (int) Math.floor(storedXp);
        var fraction = storedXp - whole;

        if (fraction > 0.0F && level.random.nextFloat() < fraction) {
            whole++;
        }

        storedXp = 0.0F;

        if (whole > 0) {
            ExperienceOrb.award(level, position, whole);
        }

        setChanged();
    }

    private Direction facing() {
        var state = getBlockState();

        return state.hasProperty(ElectricMachineBlock.FACING) ? state.getValue(ElectricMachineBlock.FACING) : Direction.NORTH;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Client
    // ------------------------------------------------------------------------------------------------------------

    public static void clientTick(ElectricMachineBlockEntity blockEntity) {
        clientTicker.accept(blockEntity);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Container
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Each side's item port: IN exposes the input, OUT the outputs, BOTH both, OFF nothing. Left and right as seen from
     * the front.
     * <p>
     * Whatever a side allows, only the input slot can be inserted into (filter and recipe permitting) and only output
     * slots extracted from, so BOTH cannot duplicate. The fill and upgrade slots are never exposed.
     */
    @Override
    public int @NotNull [] getSlotsForFace(@NotNull Direction side) {
        return switch (itemPorts[faceOf(side)]) {
            case IN -> slotsIn;
            case OUT -> slotsOut;
            case BOTH -> slotsBoth;
            case OFF -> SLOTS_NONE;
        };
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, @NotNull ItemStack stack, @Nullable Direction direction) {
        return isInputSlot(slot) && (direction == null || itemPorts[faceOf(direction)].allowsIn()) && filterAllows(stack) && hasRecipeFor(
            stack
        ) && matchesOtherInputs(slot, stack) && isLeastFilledInput(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, @NotNull ItemStack stack, @NotNull Direction direction) {
        return isOutputSlot(slot) && itemPorts[faceOf(direction)].allowsOut();
    }

    private int faceOf(Direction side) {
        return com.human.common.gameplay.machine.MachinePorts.Face.of(side, facing()).ordinal();
    }

    public com.human.common.gameplay.machine.MachinePorts.Mode getItemPort(com.human.common.gameplay.machine.MachinePorts.Face face) {
        return itemPorts[face.ordinal()];
    }

    public com.human.common.gameplay.machine.MachinePorts.Mode getFluidPort(com.human.common.gameplay.machine.MachinePorts.Face face) {
        return fluidPorts[face.ordinal()];
    }

    /**
     * Sets one side. Fluid ports only exist on a machine with a tank, and only in the tank's own direction (or off): an
     * output tank cannot be filled through a side, an input tank cannot be drained.
     */
    public void setPort(
        com.human.common.gameplay.machine.MachinePorts.Face face,
        boolean fluidPort,
        com.human.common.gameplay.machine.MachinePorts.Mode mode
    ) {
        if (fluidPort) {
            var tank = kind.tank();

            if (
                tank == null || mode != com.human.common.gameplay.machine.MachinePorts.Mode.OFF && mode != (tank.output()
                    ? com.human.common.gameplay.machine.MachinePorts.Mode.OUT
                    : com.human.common.gameplay.machine.MachinePorts.Mode.IN)
            ) {
                return;
            }
        }

        var ports = fluidPort ? fluidPorts : itemPorts;

        if (ports[face.ordinal()] == mode) {
            return;
        }

        ports[face.ordinal()] = mode;
        setChanged();

        if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            com.human.common.gameplay.machine.MachinePorts.refresh(serverLevel, worldPosition);
        }
    }

    /** The old fixed layout, which is what every machine starts with - and what an old world's machines keep. */
    private void resetPorts() {
        var faces = kind.faces();
        java.util.Arrays.fill(itemPorts, com.human.common.gameplay.machine.MachinePorts.Mode.OFF);
        java.util.Arrays.fill(fluidPorts, com.human.common.gameplay.machine.MachinePorts.Mode.OFF);

        if (faces.inTop) {
            itemPorts[com.human.common.gameplay.machine.MachinePorts.Face.TOP.ordinal()] =
                com.human.common.gameplay.machine.MachinePorts.Mode.IN;
        }

        if (faces.inLeft) {
            itemPorts[com.human.common.gameplay.machine.MachinePorts.Face.LEFT.ordinal()] =
                com.human.common.gameplay.machine.MachinePorts.Mode.IN;
        }

        if (faces.outBottom) {
            itemPorts[com.human.common.gameplay.machine.MachinePorts.Face.BOTTOM.ordinal()] =
                com.human.common.gameplay.machine.MachinePorts.Mode.OUT;
        }

        if (faces.outRight) {
            itemPorts[com.human.common.gameplay.machine.MachinePorts.Face.RIGHT.ordinal()] =
                com.human.common.gameplay.machine.MachinePorts.Mode.OUT;
        }

        if (faces.inRight) {
            itemPorts[com.human.common.gameplay.machine.MachinePorts.Face.RIGHT.ordinal()] =
                com.human.common.gameplay.machine.MachinePorts.Mode.IN;
        }

        if (faces.outLeft) {
            itemPorts[com.human.common.gameplay.machine.MachinePorts.Face.LEFT.ordinal()] =
                com.human.common.gameplay.machine.MachinePorts.Mode.OUT;
        }

        var tank = kind.tank();

        if (tank != null) {
            if (tank.output()) {
                fluidPorts[com.human.common.gameplay.machine.MachinePorts.Face.BOTTOM.ordinal()] =
                    com.human.common.gameplay.machine.MachinePorts.Mode.OUT;
            } else {
                fluidPorts[kind.fluidInFace().ordinal()] = com.human.common.gameplay.machine.MachinePorts.Mode.IN;
            }
        }
    }

    @Override
    public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
        return isInputSlot(slot) && matchesOtherInputs(slot, stack) || isFillSlot(slot) && MachineFluidItems.isFillable(stack);
    }

    @Override
    public int getContainerSize() {
        return items.size();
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
        var previous = items.get(slot);
        var changedInput = isInputSlot(slot) && !ItemStack.isSameItemSameComponents(previous, stack);

        items.set(slot, stack);
        stack.limitSize(getMaxStackSize(stack));

        if (changedInput) {
            progress = 0;
        }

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

    public NonNullList<ItemStack> getItems() {
        return items;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Menu
    // ------------------------------------------------------------------------------------------------------------

    @Override
    public @NotNull Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory, @NotNull Player player) {
        return new ElectricMachineMenu(kind, containerId, inventory, this);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Save
    // ------------------------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(tag, items, true, registries, itemsUnread);
        tag.putInt(NBT_PROGRESS, progress);
        tag.putInt(NBT_TOTAL, total);
        tag.putBoolean(NBT_ENABLED, enabled);
        tag.putString(NBT_PRIORITY, priority.id());
        tag.putFloat(NBT_XP, storedXp);
        tag.put(NBT_FILTER, com.blib.api.common.inventory.v1.UnreadItems.saveContainer(filter, registries, filterUnread));
        tag.put(NBT_UPGRADES, com.blib.api.common.inventory.v1.UnreadItems.saveContainer(upgrades, registries, upgradesUnread));
        tag.putInt(NBT_REDSTONE, redstoneMode.ordinal());
        tag.putInt(NBT_PORTS_ITEMS, com.human.common.gameplay.machine.MachinePorts.pack(itemPorts));
        tag.putInt(NBT_PORTS_FLUIDS, com.human.common.gameplay.machine.MachinePorts.pack(fluidPorts));

        if (!fluid.isEmpty()) {
            tag.putString(NBT_FLUID, BuiltInRegistries.FLUID.getKey(fluid.fluid()).toString());
            tag.putInt(NBT_FLUID_AMOUNT, fluid.amount());
        }

        com.human.common.gameplay.fluid.UnreadFluid.writeBack(tag, unreadFluid, fluid.isEmpty());

        tag.putBoolean(NBT_KEEP_ITEMS, keepItemOutput);
        tag.putBoolean(NBT_KEEP_FLUID, keepFluidOutput);
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag itemsUnread = new net.minecraft.nbt.ListTag();

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag upgradesUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        // A client update carrying only the tank (vaporizer): read the tank, touch nothing else.
        if (tag.getBoolean(NBT_CLIENT_SYNC)) {
            var syncedId = net.minecraft.resources.ResourceLocation.tryParse(tag.getString(NBT_FLUID));
            var synced = syncedId == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(syncedId);

            fluid = FluidContent.of(synced, Math.min(tag.getInt(NBT_FLUID_AMOUNT), getCapacity()));
            return;
        }

        super.loadAdditional(tag, registries);
        items.clear();
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag, items, registries, itemsUnread);
        progress = Math.max(0, tag.getInt(NBT_PROGRESS));
        total = Math.max(0, tag.getInt(NBT_TOTAL));
        // Absent means ON: a machine saved before this field existed, or a pasted tag, comes back working.
        enabled = !tag.contains(NBT_ENABLED) || tag.getBoolean(NBT_ENABLED);
        priority = MachinePriority.byId(tag.getString(NBT_PRIORITY));
        storedXp = Math.max(0.0F, tag.getFloat(NBT_XP));
        com.blib.api.common.inventory.v1.UnreadItems.loadContainer(
            filter,
            tag.getList(NBT_FILTER, net.minecraft.nbt.Tag.TAG_COMPOUND),
            registries,
            filterUnread
        );
        if (tag.contains(NBT_UPGRADES)) {
            com.blib.api.common.inventory.v1.UnreadItems.loadContainer(
                upgrades,
                tag.getList(NBT_UPGRADES, net.minecraft.nbt.Tag.TAG_COMPOUND),
                registries,
                upgradesUnread
            );
        } else if (tag.contains(NBT_HUB)) {
            // A machine saved before the upgrade slots: its hub chip moves into the first slot, so nothing is lost.
            var old = new SimpleContainer(1);
            old.fromTag(tag.getList(NBT_HUB, net.minecraft.nbt.Tag.TAG_COMPOUND), registries);
            upgrades.setItem(0, old.getItem(0));
        }

        redstoneMode = com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode.byOrdinal(tag.getInt(NBT_REDSTONE));
        recountUpgrades();

        // A machine saved before ports existed keeps its old fixed layout - the defaults.
        resetPorts();

        if (tag.contains(NBT_PORTS_ITEMS)) {
            var packed = tag.getInt(NBT_PORTS_ITEMS);

            for (var face : com.human.common.gameplay.machine.MachinePorts.Face.values()) {
                itemPorts[face.ordinal()] = com.human.common.gameplay.machine.MachinePorts.unpack(packed, face);
            }
        }

        if (tag.contains(NBT_PORTS_FLUIDS)) {
            var packed = tag.getInt(NBT_PORTS_FLUIDS);

            for (var face : com.human.common.gameplay.machine.MachinePorts.Face.values()) {
                fluidPorts[face.ordinal()] = com.human.common.gameplay.machine.MachinePorts.unpack(packed, face);
            }
        }

        // A fluid from a mod since removed reads back as EMPTY rather than failing the load.
        var fluidId = net.minecraft.resources.ResourceLocation.tryParse(tag.getString(NBT_FLUID));
        unreadFluid = com.human.common.gameplay.fluid.UnreadFluid.keep(tag, NBT_FLUID, NBT_FLUID_AMOUNT);
        var loaded = fluidId == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.get(fluidId);

        fluid = FluidContent.of(loaded, Math.min(tag.getInt(NBT_FLUID_AMOUNT), getCapacity()));
        // Absent means ON, like "enabled": a press saved before these switches existed keeps everything.
        keepItemOutput = !tag.contains(NBT_KEEP_ITEMS) || tag.getBoolean(NBT_KEEP_ITEMS);
        keepFluidOutput = !tag.contains(NBT_KEEP_FLUID) || tag.getBoolean(NBT_KEEP_FLUID);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Kept on break: stored items, fluids and settings. Work in progress is not.
    // ------------------------------------------------------------------------------------------------------------

    /**
     * What the broken machine's item carries: slots then cards as {@code minecraft:container}, the tank as {@code
     * avp_human:fluid_content}, settings as {@code avp_human:machine_settings}. The job in progress is not kept and
     * stored experience drops as orbs. Each part is written only when non-empty, so an untouched machine still stacks.
     */
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);
        // Removed-mod entries ride along in the dropped item and come back when it is placed (UnreadItems.carry).
        com.blib.api.common.inventory.v1.UnreadItems.carry(
            components,
            mapWithFluid(
                java.util.Map.of("itemsUnread", itemsUnread, "upgradesUnread", upgradesUnread, "filterUnread", filterUnread),
                "unreadFluid",
                unreadFluid
            )
        );

        var all = NonNullList.withSize(items.size() + UPGRADE_SLOTS, ItemStack.EMPTY);
        var any = false;

        for (var slot = 0; slot < items.size(); slot++) {
            all.set(slot, items.get(slot).copy());
            any |= !items.get(slot).isEmpty();
        }

        for (var slot = 0; slot < UPGRADE_SLOTS; slot++) {
            all.set(items.size() + slot, upgrades.getItem(slot).copy());
            any |= !upgrades.getItem(slot).isEmpty();
        }

        if (any) {
            components.set(
                net.minecraft.core.component.DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.fromItems(all)
            );
        }

        if (!fluid.isEmpty()) {
            components.set(com.human.common.registry.init.HumanDataComponents.FLUID_CONTENT.get(), fluid);
        }

        if (level != null) {
            var settings = new CompoundTag();

            writeKeptSettings(settings, level.registryAccess());

            if (!settings.equals(defaultKeptSettings(level.registryAccess()))) {
                components.set(
                    com.human.common.registry.init.HumanDataComponents.MACHINE_SETTINGS.get(),
                    net.minecraft.world.item.component.CustomData.of(settings)
                );
            }
        }
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.world.level.block.entity.BlockEntity.@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        com.blib.api.common.inventory.v1.UnreadItems.restore(
            input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
            "itemsUnread",
            itemsUnread
        );
        com.blib.api.common.inventory.v1.UnreadItems.restore(
            input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
            "upgradesUnread",
            upgradesUnread
        );
        com.blib.api.common.inventory.v1.UnreadItems.restore(
            input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
            "filterUnread",
            filterUnread
        );
        if (
            com.blib.api.common.inventory.v1.UnreadItems.restoreTag(
                input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
                "unreadFluid"
            ) instanceof net.minecraft.nbt.CompoundTag keptFluid
        ) {
            unreadFluid = keptFluid;
        }

        var contents = input.get(net.minecraft.core.component.DataComponents.CONTAINER);

        if (contents != null) {
            var all = NonNullList.withSize(items.size() + UPGRADE_SLOTS, ItemStack.EMPTY);

            contents.copyInto(all);

            for (var slot = 0; slot < items.size(); slot++) {
                items.set(slot, all.get(slot));
            }

            for (var slot = 0; slot < UPGRADE_SLOTS; slot++) {
                upgrades.setItem(slot, all.get(items.size() + slot));
            }
        }

        var carried = input.get(com.human.common.registry.init.HumanDataComponents.FLUID_CONTENT.get());

        if (carried != null && !carried.isEmpty()) {
            fluid = FluidContent.of(carried.fluid(), Math.min(carried.amount(), getCapacity()));
        }

        var settings = input.get(com.human.common.registry.init.HumanDataComponents.MACHINE_SETTINGS.get());

        if (settings != null && level != null) {
            readKeptSettings(settings.copyTag(), level.registryAccess());
        }

        recountUpgrades();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(@NotNull CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("Items");
        tag.remove(NBT_UPGRADES);
        tag.remove(NBT_FLUID);
        tag.remove(NBT_FLUID_AMOUNT);
    }

    /** Anything this machine would carry onto its item - for the creative-mode drop, which skips the loot table. */
    public boolean hasKeptContents() {
        if (!fluid.isEmpty()) {
            return true;
        }

        for (var stack : items) {
            if (!stack.isEmpty()) {
                return true;
            }
        }

        for (var slot = 0; slot < UPGRADE_SLOTS; slot++) {
            if (!upgrades.getItem(slot).isEmpty()) {
                return true;
            }
        }

        return level != null && !keptSettingsTag(level.registryAccess()).equals(defaultKeptSettings(level.registryAccess()));
    }

    private CompoundTag keptSettingsTag(HolderLookup.Provider registries) {
        var tag = new CompoundTag();

        writeKeptSettings(tag, registries);

        return tag;
    }

    /**
     * The settings a player chose. Subclasses add their own (the distributor's chamber and modes) and must write them
     * the same way in {@link #writeDefaultKeptSettings}, so an untouched machine compares equal to a new one.
     */
    protected void writeKeptSettings(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean(NBT_ENABLED, enabled);
        tag.putString(NBT_PRIORITY, priority.id());
        tag.putInt(NBT_REDSTONE, redstoneMode.ordinal());
        tag.putInt(NBT_PORTS_ITEMS, com.human.common.gameplay.machine.MachinePorts.pack(itemPorts));
        tag.putInt(NBT_PORTS_FLUIDS, com.human.common.gameplay.machine.MachinePorts.pack(fluidPorts));
        tag.putBoolean(NBT_KEEP_ITEMS, keepItemOutput);
        tag.putBoolean(NBT_KEEP_FLUID, keepFluidOutput);

        if (!filter.isEmpty()) {
            tag.put(NBT_FILTER, com.blib.api.common.inventory.v1.UnreadItems.saveContainer(filter, registries, filterUnread));
        }
    }

    /** What a brand-new machine of this kind would write - the comparison that keeps untouched machines stackable. */
    protected void writeDefaultKeptSettings(CompoundTag tag) {
        var savedItems = itemPorts.clone();
        var savedFluids = fluidPorts.clone();

        resetPorts();
        tag.putBoolean(NBT_ENABLED, true);
        tag.putString(NBT_PRIORITY, MachinePriority.DEFAULT.id());
        tag.putInt(NBT_REDSTONE, com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode.IGNORE.ordinal());
        tag.putInt(NBT_PORTS_ITEMS, com.human.common.gameplay.machine.MachinePorts.pack(itemPorts));
        tag.putInt(NBT_PORTS_FLUIDS, com.human.common.gameplay.machine.MachinePorts.pack(fluidPorts));
        tag.putBoolean(NBT_KEEP_ITEMS, true);
        tag.putBoolean(NBT_KEEP_FLUID, true);
        System.arraycopy(savedItems, 0, itemPorts, 0, itemPorts.length);
        System.arraycopy(savedFluids, 0, fluidPorts, 0, fluidPorts.length);
    }

    private CompoundTag defaultKeptSettings(HolderLookup.Provider registries) {
        var tag = new CompoundTag();

        writeDefaultKeptSettings(tag);

        return tag;
    }

    protected void readKeptSettings(CompoundTag tag, HolderLookup.Provider registries) {
        enabled = !tag.contains(NBT_ENABLED) || tag.getBoolean(NBT_ENABLED);
        priority = MachinePriority.byId(tag.getString(NBT_PRIORITY));
        redstoneMode = com.human.common.gameplay.machine.MachineUpgrades.RedstoneMode.byOrdinal(tag.getInt(NBT_REDSTONE));

        if (tag.contains(NBT_PORTS_ITEMS)) {
            var packed = tag.getInt(NBT_PORTS_ITEMS);

            for (var face : com.human.common.gameplay.machine.MachinePorts.Face.values()) {
                itemPorts[face.ordinal()] = com.human.common.gameplay.machine.MachinePorts.unpack(packed, face);
            }
        }

        if (tag.contains(NBT_PORTS_FLUIDS)) {
            var packed = tag.getInt(NBT_PORTS_FLUIDS);

            for (var face : com.human.common.gameplay.machine.MachinePorts.Face.values()) {
                fluidPorts[face.ordinal()] = com.human.common.gameplay.machine.MachinePorts.unpack(packed, face);
            }
        }

        keepItemOutput = !tag.contains(NBT_KEEP_ITEMS) || tag.getBoolean(NBT_KEEP_ITEMS);
        keepFluidOutput = !tag.contains(NBT_KEEP_FLUID) || tag.getBoolean(NBT_KEEP_FLUID);

        if (tag.contains(NBT_FILTER)) {
            com.blib.api.common.inventory.v1.UnreadItems.loadContainer(
                filter,
                tag.getList(NBT_FILTER, net.minecraft.nbt.Tag.TAG_COMPOUND),
                registries,
                filterUnread
            );
        }
    }

    private static java.util.Map<String, net.minecraft.nbt.Tag> mapWithFluid(
        java.util.Map<String, net.minecraft.nbt.ListTag> lists,
        String fluidName,
        @org.jetbrains.annotations.Nullable net.minecraft.nbt.CompoundTag fluid
    ) {
        var all = new java.util.HashMap<String, net.minecraft.nbt.Tag>(lists);

        if (fluid != null) {
            all.put(fluidName, fluid);
        }

        return all;
    }
}
