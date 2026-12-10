package com.human.common.gameplay.power.fuse;

import com.human.common.gameplay.block.entity.power.PowerConsumerBlockEntity;
import com.human.common.gameplay.block.entity.power.PowerNodeBlockEntity;
import com.human.common.gameplay.machine.MachinePriority;
import com.human.common.gameplay.power.PowerNode;
import com.human.common.gameplay.power.upgrade.BatteryUpgrade;
import com.human.common.gameplay.power.upgrade.BatteryUpgradeItem;
import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * The fuse panel, a wireless hub fed at the back. It stores nothing and has no idle draw: each tick it asks the grid
 * for what its bound devices ask for. Up to {@value #BASE_DEVICES} devices plus {@value #DEVICES_PER_CARD} per capacity
 * card, within {@value #RANGE} blocks, each bound to one panel with the wiring tool. Sentry turrets are entities, kept
 * by id and paid first. At most {@value #MAX_DEVICES_EVER} lookups a tick; unloaded devices are skipped.
 */
public class FusePanelBlockEntity extends PowerNodeBlockEntity implements PowerNode.PowerConsumer, MenuProvider {

    public static final int BASE_DEVICES = 16;

    public static final int DEVICES_PER_CARD = 8;

    public static final int UPGRADE_SLOTS = 4;

    public static final int MAX_DEVICES_EVER = BASE_DEVICES + DEVICES_PER_CARD * UPGRADE_SLOTS;

    /** A 32-block radius. */
    public static final int RANGE = 32;

    private static final int PRUNE_INTERVAL = 40;

    private static final String NBT_DEVICES = "devices";

    private static final String NBT_DEVICE_OFFSETS = "deviceOffsets";

    /** Whether the devices were read from offsets (true) or from an older save's world positions. */
    private boolean devicesFromOffsets = true;

    private static final String NBT_UPGRADES = "upgrades";

    private static final String NBT_PRIORITY = "priority";

    private static final String NBT_SENTRIES = "sentries";

    /** A bound turret: its id, and where it stands (turrets do not move - kept for the screen and the range check). */
    public record BoundSentry(
        java.util.UUID id,
        BlockPos pos
    ) {}

    private final List<BoundSentry> sentries = new ArrayList<>();

    private final List<BlockPos> devices = new ArrayList<>();

    private final SimpleContainer upgrades = new SimpleContainer(UPGRADE_SLOTS) {

        @Override
        public boolean canPlaceItem(int slot, @NotNull ItemStack stack) {
            return isCapacityCard(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            FusePanelBlockEntity.this.setChanged();
        }
    };

    private MachinePriority priority = MachinePriority.DEFAULT;

    public FusePanelBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.FUSE_PANEL.get(), pos, state);
    }

    public static boolean isCapacityCard(ItemStack stack) {
        return stack.getItem() instanceof BatteryUpgradeItem card && card.getUpgrade() == BatteryUpgrade.CAPACITY;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Binding
    // ------------------------------------------------------------------------------------------------------------

    public List<BlockPos> getDevices() {
        return devices;
    }

    public boolean isBound(BlockPos pos) {
        return devices.contains(pos);
    }

    public List<BoundSentry> getSentries() {
        return sentries;
    }

    /** Block devices and turrets together - what the device limit counts. */
    public int getBoundCount() {
        return devices.size() + sentries.size();
    }

    /**
     * Built into or landed from a ship: block devices that moved with it follow to their new spot, ones left behind are
     * unbound. Sentries are bound by id, so they stay bound; their remembered spot follows if it was part of the move.
     */
    @Override
    public void onShipMove(com.human.common.gameplay.ship.ShipMove move) {
        super.onShipMove(move);

        var kept = new ArrayList<BlockPos>();

        for (var device : devices) {
            // Read back from offsets at the new spot: follow each from where this panel was.
            var now = move.remapLoaded(worldPosition, device);

            if (now != null) {
                kept.add(now);
            }
        }

        devices.clear();
        devices.addAll(kept);

        for (int index = 0; index < sentries.size(); index++) {
            var sentry = sentries.get(index);
            var now = move.remap(sentry.pos());

            if (now != null) {
                sentries.set(index, new BoundSentry(sentry.id(), now));
            }
        }

        setChanged();
    }

    /**
     * Placed by a structure: each bound device turns with the structure, so devices placed with it stay bound. Links
     * saved from older world positions are kept only for devices inside the saved structure; links saved as offsets are
     * always kept (a device not saved with the structure leaves a binding to an empty spot). Bound sentries are
     * dropped, since structure-placed entities get new ids.
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        super.onStructurePlaced(mirror, rotation);

        var kept = new ArrayList<BlockPos>();

        for (var device : devices) {
            var now = com.human.common.gameplay.worldgen.structure.StructurePlacement.relink(
                worldPosition,
                device,
                devicesFromOffsets,
                mirror,
                rotation
            );

            if (now != null) {
                kept.add(now);
            }
        }

        devices.clear();
        devices.addAll(kept);
        sentries.clear();
        setChanged();
    }

    /**
     * A sentry remembers its panel by position, so each loaded turret still naming the old position is pointed at the
     * new one. An unloaded turret keeps the old position and the unbind check later lets it go.
     */
    @Override
    public void afterShipMove(com.human.common.gameplay.ship.ShipMove move) {
        var old = move.original(worldPosition);

        if (old == null) {
            return;
        }

        for (var sentry : sentries) {
            if (
                move.level().getEntity(sentry.id()) instanceof com.human.common.gameplay.entity.machine.SentryTurret turret
                    && old.equals(turret.getFusePanel())
            ) {
                turret.setFusePanel(worldPosition);
            }
        }
    }

    public boolean isBoundSentry(java.util.UUID id) {
        for (var sentry : sentries) {
            if (sentry.id().equals(id)) {
                return true;
            }
        }

        return false;
    }

    public void bindSentry(java.util.UUID id, BlockPos pos) {
        if (!isBoundSentry(id)) {
            sentries.add(new BoundSentry(id, pos.immutable()));
            changed();
        }
    }

    public void unbindSentry(java.util.UUID id) {
        if (sentries.removeIf(sentry -> sentry.id().equals(id))) {
            changed();
        }
    }

    /** A bound turret that is loaded, still points at this panel and is in range - or null. */
    private com.human.common.gameplay.entity.machine.@Nullable SentryTurret sentry(Level level, BoundSentry bound) {
        if (!(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return null;
        }

        return serverLevel.getEntity(bound.id()) instanceof com.human.common.gameplay.entity.machine.SentryTurret turret
            && turret.isAlive()
            && worldPosition.equals(turret.getFusePanel())
            && isInRange(turret.blockPosition()) ? turret : null;
    }

    /** {@value #BASE_DEVICES}, plus {@value #DEVICES_PER_CARD} for each capacity card. */
    public int getDeviceCapacity() {
        var cards = 0;

        for (var slot = 0; slot < upgrades.getContainerSize(); slot++) {
            if (isCapacityCard(upgrades.getItem(slot))) {
                cards++;
            }
        }

        return BASE_DEVICES + DEVICES_PER_CARD * cards;
    }

    public boolean isInRange(BlockPos pos) {
        return pos.distSqr(worldPosition) <= (double) RANGE * RANGE;
    }

    /** Adds a device - the caller has checked range, capacity and that it may bind. */
    public void bind(BlockPos pos) {
        if (!devices.contains(pos)) {
            devices.add(pos.immutable());
            changed();
        }
    }

    public void unbind(BlockPos pos) {
        if (devices.remove(pos)) {
            changed();
        }
    }

    /** Releases every loaded device - the panel is being broken. */
    public void releaseAll() {
        if (level == null) {
            return;
        }

        for (var pos : devices) {
            if (
                level.isLoaded(pos) && level.getBlockEntity(pos) instanceof PowerConsumerBlockEntity device
                    && worldPosition.equals(device.getFusePanel())
            ) {
                device.setFusePanel(null);
            }
        }

        for (var bound : sentries) {
            var turret = sentry(level, bound);

            if (turret != null) {
                turret.setFusePanel(null);
            }
        }

        devices.clear();
        sentries.clear();
    }

    private void changed() {
        setChanged();

        // Power nodes publish their whole tag to clients on update - that is how the screen's device list arrives.
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    /** A bound device that is loaded, still points at this panel, may still bind, and is in range - or null. */
    private @Nullable PowerConsumerBlockEntity device(Level level, BlockPos pos) {
        if (!level.isLoaded(pos) || !isInRange(pos)) {
            return null;
        }

        return level.getBlockEntity(pos) instanceof PowerConsumerBlockEntity device
            && worldPosition.equals(device.getFusePanel())
            && device.canBindToFusePanel() ? device : null;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Power
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Cables connect at the back, the top and the bottom. Cables, the grid walk and the wiring tool all ask this one
     * method.
     */
    @Override
    public boolean canConnectOn(Direction direction) {
        var state = getBlockState();
        var facing = state.hasProperty(HorizontalDirectionalBlock.FACING)
            ? state.getValue(HorizontalDirectionalBlock.FACING)
            : Direction.NORTH;

        return direction == facing.getOpposite() || direction == Direction.UP || direction == Direction.DOWN;
    }

    @Override
    public long getRequestedPower() {
        if (level == null) {
            return 0L;
        }

        var total = 0L;
        var slots = getDeviceCapacity();

        for (var bound : sentries) {
            if (slots-- <= 0) {
                return total;
            }

            var turret = sentry(level, bound);

            if (turret != null) {
                total += turret.getPanelRequest();
            }
        }

        for (var pos : devices) {
            if (slots-- <= 0) {
                return total;
            }

            var device = device(level, pos);

            if (device != null) {
                total += Math.max(0L, device.getRequestedPower());
            }
        }

        return total;
    }

    /** Hands the payment to the devices, most urgent first, and returns only what they took. */
    @Override
    public long receivePower(long maxAmount) {
        if (level == null || maxAmount <= 0L) {
            return 0L;
        }

        var remaining = maxAmount;

        // Only devices within the capacity are powered: removing a capacity card leaves the extras listed (count shown
        // red) but unpowered - turrets first, then block devices in binding order.
        var slots = getDeviceCapacity();

        // Turrets first - the base's defence.
        for (var entry : sentries) {
            if (slots-- <= 0) {
                return maxAmount - remaining;
            }

            var turret = sentry(level, entry);

            if (turret != null && remaining > 0L) {
                remaining -= turret.receivePanelPower(Math.min(remaining, turret.getPanelRequest()));
            }
        }

        var bound = new ArrayList<PowerConsumerBlockEntity>(devices.size());

        for (var pos : devices) {
            if (slots-- <= 0) {
                break;
            }

            var device = device(level, pos);

            if (device != null && device.getRequestedPower() > 0L) {
                bound.add(device);
            }
        }

        bound.sort(Comparator.comparingInt(PowerConsumerBlockEntity::getPowerPriority));

        for (var device : bound) {
            var wanted = device.getRequestedPower();

            if (wanted <= remaining) {
                remaining -= Math.max(0L, device.receivePower(wanted));
            }
        }

        return maxAmount - remaining;
    }

    @Override
    public int getPowerPriority() {
        return priority.band();
    }

    public MachinePriority getPriority() {
        return priority;
    }

    /** The Priority side button picks a value directly. */
    public void setPriority(MachinePriority priority) {
        if (this.priority != priority) {
            this.priority = priority;
            setChanged();
        }
    }

    public void cyclePriority() {
        priority = priority.next();
        setChanged();
    }

    @Override
    public void serverTick(Level level, BlockPos blockPos, BlockState blockState) {
        super.serverTick(level, blockPos, blockState);

        // Drop devices that moved to another panel or were broken - only once they are loaded, so an unloaded device
        // keeps its place.
        if (level.getGameTime() % PRUNE_INTERVAL == 0) {
            var removed = devices.removeIf(
                pos -> level.isLoaded(pos)
                    && !(level.getBlockEntity(pos) instanceof PowerConsumerBlockEntity device && blockPos.equals(device.getFusePanel()))
            );

            // A loaded turret that no longer points back was unbound elsewhere (or saved without the binding after a
            // crash); drop it so it cannot hold a slot. A merely unloaded turret keeps its place.
            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                removed |= sentries.removeIf(
                    bound -> serverLevel.getEntity(bound.id()) instanceof com.human.common.gameplay.entity.machine.SentryTurret turret
                        && !blockPos.equals(turret.getFusePanel())
                );
            }

            if (removed) {
                changed();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Menu and save
    // ------------------------------------------------------------------------------------------------------------

    public SimpleContainer getUpgrades() {
        return upgrades;
    }

    @Override
    public @NotNull Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int containerId, @NotNull Inventory inventory, @NotNull Player player) {
        return new FusePanelMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        var list = new net.minecraft.nbt.ListTag();
        var offsets = new net.minecraft.nbt.ListTag();

        for (var pos : devices) {
            list.add(LongTag.valueOf(pos.asLong()));
            var offset = pos.subtract(worldPosition);
            offsets.add(new net.minecraft.nbt.IntArrayTag(new int[] { offset.getX(), offset.getY(), offset.getZ() }));
        }

        tag.put(NBT_DEVICES, list);
        // Also as offsets, so the panel keeps its devices when copied, pasted or moved. The world positions stay for
        // older versions of the mod.
        tag.put(NBT_DEVICE_OFFSETS, offsets);

        var sentryList = new net.minecraft.nbt.ListTag();

        for (var sentry : sentries) {
            var entry = new CompoundTag();

            entry.putUUID("id", sentry.id());
            entry.putLong("pos", sentry.pos().asLong());
            sentryList.add(entry);
        }

        tag.put(NBT_SENTRIES, sentryList);
        tag.put(NBT_UPGRADES, com.blib.api.common.inventory.v1.UnreadItems.saveContainer(upgrades, registries, upgradesUnread));
        tag.putString(NBT_PRIORITY, priority.id());
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag upgradesUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        devices.clear();
        devicesFromOffsets = tag.contains(NBT_DEVICE_OFFSETS, Tag.TAG_LIST);

        if (devicesFromOffsets) {
            for (var entry : tag.getList(NBT_DEVICE_OFFSETS, Tag.TAG_INT_ARRAY)) {
                var offset = ((net.minecraft.nbt.IntArrayTag) entry).getAsIntArray();

                if (offset.length == 3) {
                    devices.add(worldPosition.offset(offset[0], offset[1], offset[2]));
                }
            }
        } else {
            for (var entry : tag.getList(NBT_DEVICES, Tag.TAG_LONG)) {
                devices.add(BlockPos.of(((LongTag) entry).getAsLong()));
            }
        }

        sentries.clear();

        for (var entry : tag.getList(NBT_SENTRIES, Tag.TAG_COMPOUND)) {
            var compound = (CompoundTag) entry;

            if (compound.hasUUID("id")) {
                sentries.add(new BoundSentry(compound.getUUID("id"), BlockPos.of(compound.getLong("pos"))));
            }
        }

        com.blib.api.common.inventory.v1.UnreadItems.loadContainer(
            upgrades,
            tag.getList(NBT_UPGRADES, Tag.TAG_COMPOUND),
            registries,
            upgradesUnread
        );
        priority = MachinePriority.byId(tag.getString(NBT_PRIORITY));
    }

    // A broken fuse panel keeps its upgrade cards (and priority) on its item, like every machine. Its bindings are
    // released when it goes.
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);
        // Removed-mod entries ride along in the dropped item and come back when it is placed (UnreadItems.carry).
        com.blib.api.common.inventory.v1.UnreadItems.carry(components, java.util.Map.of("upgradesUnread", upgradesUnread));

        if (!upgrades.isEmpty()) {
            var all = net.minecraft.core.NonNullList.withSize(upgrades.getContainerSize(), ItemStack.EMPTY);

            for (var slot = 0; slot < upgrades.getContainerSize(); slot++) {
                all.set(slot, upgrades.getItem(slot).copy());
            }

            components.set(
                net.minecraft.core.component.DataComponents.CONTAINER,
                net.minecraft.world.item.component.ItemContainerContents.fromItems(all)
            );
        }

        if (priority != MachinePriority.DEFAULT) {
            var settings = new CompoundTag();

            settings.putString(NBT_PRIORITY, priority.id());
            components.set(
                com.human.common.registry.init.HumanDataComponents.MACHINE_SETTINGS.get(),
                net.minecraft.world.item.component.CustomData.of(settings)
            );
        }
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.world.level.block.entity.BlockEntity.@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        com.blib.api.common.inventory.v1.UnreadItems.restore(
            input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
            "upgradesUnread",
            upgradesUnread
        );

        var contents = input.get(net.minecraft.core.component.DataComponents.CONTAINER);

        if (contents != null) {
            var all = net.minecraft.core.NonNullList.withSize(upgrades.getContainerSize(), ItemStack.EMPTY);

            contents.copyInto(all);

            for (var slot = 0; slot < upgrades.getContainerSize(); slot++) {
                upgrades.setItem(slot, all.get(slot));
            }
        }

        var settings = input.get(com.human.common.registry.init.HumanDataComponents.MACHINE_SETTINGS.get());

        if (settings != null) {
            priority = MachinePriority.byId(settings.copyTag().getString(NBT_PRIORITY));
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(@NotNull CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(NBT_UPGRADES);
    }
}
