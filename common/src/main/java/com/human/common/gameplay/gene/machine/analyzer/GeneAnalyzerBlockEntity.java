package com.human.common.gameplay.gene.machine.analyzer;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.human.common.gameplay.block.entity.power.PowerConsumerBlockEntity;
import com.human.common.gameplay.gene.GeneColours;
import com.human.common.gameplay.gene.discovery.GeneDiscoveries;
import com.human.common.gameplay.item.SyringeItem;
import com.human.common.gameplay.power.PowerSystem;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.HumanGeneAnalyzer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.UUID;

/**
 * The Gene Analyzer's core: sample tray, scan and clips. Shows its idle look whenever the grid has supply (checked once
 * a second) with no idle draw; draws {@link #SCAN_POWER} per tick only while scanning, advancing only on paid ticks. A
 * finished scan of a syringe discovers its genes and donor for the player who loaded it. Base clips: off / power_on,
 * idle / load, scan (50% speed) / finish; a second track carries progress_50/100.
 */
public class GeneAnalyzerBlockEntity extends PowerConsumerBlockEntity {

    /** 12 seconds - two passes of the scanner at its 50%-speed clip. */
    public static final int SCAN_TICKS = 240;

    public static final long SCAN_POWER = 32L;

    public static final int SAMPLE_SLOT = 0;

    public static final int PAPER_SLOT = 1;

    public static final int DYE_SLOT = 2;

    public static final int DOCUMENT_SLOT = 3;

    private static final int SUPPLY_CHECK_TICKS = 20;

    private static final String NBT_ITEMS = "Items";

    private static final String NBT_PROGRESS = "Progress";

    private static final String NBT_LOADER = "Loader";

    private static final String NBT_SUPPLIED = "Supplied";

    private final SimpleContainer items = new SimpleContainer(4);

    private int progress;

    private @Nullable UUID loader;

    private ItemStack lastSample = ItemStack.EMPTY;

    private boolean supplied;

    private int supplyTimer;

    public GeneAnalyzerBlockEntity(BlockPos pos, BlockState state) {
        super(HumanGeneAnalyzer.BLOCK_ENTITY.get(), pos, state);
        items.addListener(container -> onItemsChanged());
    }

    public static boolean accepts(ItemStack stack) {
        if (!(stack.getItem() instanceof SyringeItem)) {
            return false;
        }
        var contents = stack.get(HumanDataComponents.SYRINGE_CONTENTS.get());
        return contents != null && !contents.geneBonusDataEntries().isEmpty();
    }

    public SimpleContainer items() {
        return items;
    }

    public ItemStack sample() {
        return items.getItem(SAMPLE_SLOT);
    }

    public int progress() {
        return progress;
    }

    public boolean isDone() {
        return !sample().isEmpty() && progress >= SCAN_TICKS;
    }

    public boolean isSupplied() {
        return supplied;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Use
    // ------------------------------------------------------------------------------------------------------------

    /** Right-click: the database screen. */
    public void use(Player player) {
        player.openMenu(
            new net.minecraft.world.SimpleMenuProvider(
                (id, inventory, opener) -> new GeneAnalyzerMenu(id, inventory, this),
                Component.translatable(getBlockState().getBlock().getDescriptionId())
            )
        );
        if (player instanceof ServerPlayer serverPlayer) {
            AnalyzerDatabase.send(serverPlayer);
        }
    }

    /** Server: the player who last put something in the tray through the screen - the scan's discoveries are theirs. */
    void setLoader(@Nullable Player player) {
        loader = player == null ? null : player.getUUID();
    }

    /** A different sample in the tray restarts the scan; taking it out clears it. */
    private void onItemsChanged() {
        var sample = sample();
        if (!ItemStack.isSameItemSameComponents(sample, lastSample)) {
            lastSample = sample.copy();
            progress = 0;
            if (level != null && !level.isClientSide && !sample.isEmpty()) {
                level.playSound(null, worldPosition, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 0.6F, 1.4F);
            }
            sync();
        }
        setChanged();
    }

    // ------------------------------------------------------------------------------------------------------------
    // Power and scan
    // ------------------------------------------------------------------------------------------------------------

    /** Power from underneath only. */
    @Override
    public boolean canConnectOn(Direction direction) {
        var state = getBlockState();
        // Genetic machines take power from the bottom only; every bottom block takes a cable for this core (see the
        // block's coreThrough).
        return direction == Direction.DOWN;
    }

    @Override
    public long getRequestedPower() {
        return supplied && !sample().isEmpty() && progress < SCAN_TICKS ? SCAN_POWER : 0L;
    }

    @Override
    public void poweredTick(Level level, BlockPos pos, BlockState state) {
        checkSupply(level);
        if (!sample().isEmpty() && progress < SCAN_TICKS) {
            progress++;
            if (progress == SCAN_TICKS / 2) {
                sync();
            } else if (progress >= SCAN_TICKS) {
                finish(level);
            } else if (progress % 20 == 0) {
                setChanged();
            }
        }
    }

    @Override
    public void unpoweredTick(Level level, BlockPos pos, BlockState state) {
        checkSupply(level);
    }

    private void checkSupply(Level level) {
        if (--supplyTimer > 0 || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        supplyTimer = SUPPLY_CHECK_TICKS;
        var grid = PowerSystem.get(serverLevel).gridAt(worldPosition);
        var nowSupplied = grid != null && grid.hasSupply();
        if (nowSupplied != supplied) {
            supplied = nowSupplied;
            sync();
        }
    }

    /** The scan is done: what the sample holds goes into the loading player's database. */
    private void finish(Level level) {
        level.playSound(null, worldPosition, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.6F, 1.6F);
        // The scan stamps the syringe ANALYZED whoever loaded it, online or not. Its genes then show to anyone (names
        // still per player).
        SyringeItem.markAnalyzed(sample());
        // The sample changed in place: remembered as it is now, or the next inventory change took it for a new sample
        // and
        // restarted the finished scan.
        lastSample = sample().copy();
        if (
            loader != null && level instanceof ServerLevel serverLevel && serverLevel.getServer()
                .getPlayerList()
                .getPlayer(loader) instanceof ServerPlayer player
        ) {
            var sample = sample();
            var contents = sample.get(HumanDataComponents.SYRINGE_CONTENTS.get());
            var genes = new ArrayList<net.minecraft.resources.ResourceLocation>();
            if (contents != null) {
                contents.geneBonusDataEntries().forEach(entry -> genes.add(entry.id()));
            }
            var donor = SyringeItem.donorOf(sample);
            EntityType<?> species = donor == null ? null : EntityType.byString(donor).orElse(null);
            // Genes are taught only once the donor species is profiled (read alive with the gene reader); otherwise
            // names
            // stay ???.
            if (GeneDiscoveries.hasProfile(serverLevel.getServer(), player.getUUID(), donor)) {
                GeneDiscoveries.discover(player, genes, species);
            }
            // Anyone looking at the database sees the new entries straight away.
            if (player.containerMenu instanceof GeneAnalyzerMenu) {
                AnalyzerDatabase.send(player);
            }
        }
        setChanged();
        sync();
    }

    // ------------------------------------------------------------------------------------------------------------
    // Client
    // ------------------------------------------------------------------------------------------------------------

    private enum Base {
        NONE,
        OFF,
        IDLE,
        SCAN,
        DONE
    }

    private static final String BASE_TRACK = "base_controller";

    public static final String DNA_TRACK = "dna";

    private static AzCommand<GeneAnalyzerBlockEntity> clip(
        String track,
        String name,
        com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehavior behavior
    ) {
        return AzCommand.<GeneAnalyzerBlockEntity>idempotent().play(AzTarget.track(track), name, behavior).build();
    }

    private static final AzCommand<GeneAnalyzerBlockEntity> OFF = clip(BASE_TRACK, "off", AzPlayBehaviors.LOOP);

    private static final AzCommand<GeneAnalyzerBlockEntity> POWER_ON = clip(BASE_TRACK, "power_on", AzPlayBehaviors.HOLD_ON_LAST_FRAME);

    private static final AzCommand<GeneAnalyzerBlockEntity> IDLE = clip(BASE_TRACK, "idle", AzPlayBehaviors.LOOP);

    private static final AzCommand<GeneAnalyzerBlockEntity> LOAD = clip(BASE_TRACK, "load", AzPlayBehaviors.HOLD_ON_LAST_FRAME);

    /** The scan clip plays at 50% (Blockbench does not save preview speed). */
    private static final AzCommand<GeneAnalyzerBlockEntity> SCAN = AzCommand.<GeneAnalyzerBlockEntity>idempotent()
        .play(AzTarget.track(BASE_TRACK), "scan", AzPlayBehaviors.LOOP)
        .setSpeed(AzTarget.track(BASE_TRACK), 0.5D)
        .build();

    private static final AzCommand<GeneAnalyzerBlockEntity> FINISH = clip(BASE_TRACK, "finish", AzPlayBehaviors.HOLD_ON_LAST_FRAME);

    private static final AzCommand<GeneAnalyzerBlockEntity> DNA_HALF = clip(DNA_TRACK, "progress_50", AzPlayBehaviors.HOLD_ON_LAST_FRAME);

    private static final AzCommand<GeneAnalyzerBlockEntity> DNA_FULL = clip(DNA_TRACK, "progress_100", AzPlayBehaviors.HOLD_ON_LAST_FRAME);

    /**
     * Both strands hidden. Only the dna track animates the strands. A held clip, not a cancel: a cancelled track lets
     * BLib ease them back to full size within a tick.
     */
    private static final AzCommand<GeneAnalyzerBlockEntity> DNA_CLEAR = clip(DNA_TRACK, "progress_0", AzPlayBehaviors.HOLD_ON_LAST_FRAME);

    /** Speed back to normal for every clip but scan. */
    private static final AzCommand<GeneAnalyzerBlockEntity> NORMAL_SPEED = AzCommand.<GeneAnalyzerBlockEntity>idempotent()
        .setSpeed(AzTarget.track(BASE_TRACK), 1.0D)
        .build();

    private Base shownBase = Base.NONE;

    private int shownDna = -1;

    /** Ticks until a chained clip follows (power_on into idle, load into scan). */
    private int chainTimer = -1;

    private @Nullable AzCommand<GeneAnalyzerBlockEntity> chained;

    public void clientTick() {
        if (level == null || com.blib.internal.client.animation.AzAnimatorAccessor.getOrNull(this) == null) {
            // No animator until the first render; the states are applied once it exists.
            return;
        }
        var hasSample = !sample().isEmpty();
        var base = !supplied ? Base.OFF : !hasSample ? Base.IDLE : progress >= SCAN_TICKS ? Base.DONE : Base.SCAN;

        if (base != shownBase) {
            var first = shownBase == Base.NONE;
            chainTimer = -1;
            chained = null;
            NORMAL_SPEED.dispatchForBlockEntity(this);
            switch (base) {
                case OFF -> OFF.dispatchForBlockEntity(this);
                case IDLE -> {
                    if (first || shownBase == Base.DONE || shownBase == Base.SCAN) {
                        IDLE.dispatchForBlockEntity(this);
                    } else {
                        POWER_ON.dispatchForBlockEntity(this);
                        chain(IDLE, 24);
                    }
                }
                case SCAN -> {
                    // The DNA strands belong to the dna track (hidden until half way, see DNA_CLEAR). Coming into view
                    // mid-scan,
                    // load runs for a moment first.
                    LOAD.dispatchForBlockEntity(this);
                    chain(SCAN, first ? 2 : 30);
                }
                case DONE -> FINISH.dispatchForBlockEntity(this);
                default -> {}
            }
            shownBase = base;
        }

        var dna = !supplied || !hasSample ? 0 : progress >= SCAN_TICKS ? 2 : progress >= SCAN_TICKS / 2 ? 1 : 0;
        if (dna != shownDna) {
            switch (dna) {
                case 1 -> DNA_HALF.dispatchForBlockEntity(this);
                case 2 -> DNA_FULL.dispatchForBlockEntity(this);
                default -> DNA_CLEAR.dispatchForBlockEntity(this);
            }
            shownDna = dna;
        }

        if (chainTimer >= 0 && --chainTimer == 0 && chained != null) {
            chained.dispatchForBlockEntity(this);
            chained = null;
            chainTimer = -1;
        }
    }

    private void chain(AzCommand<GeneAnalyzerBlockEntity> next, int ticks) {
        chained = next;
        chainTimer = ticks;
    }

    /** The sample's fluid colour for the renderer (syringe blend), or 0 for none. */
    public int sampleColour() {
        var colour = GeneColours.syringe(sample());
        return (colour >>> 24) == 0 ? 0 : colour;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Save / sync
    // ------------------------------------------------------------------------------------------------------------

    private void sync() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(
            NBT_ITEMS,
            com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(new CompoundTag(), items.getItems(), true, registries, itemsUnread)
        );
        tag.putInt(NBT_PROGRESS, progress);
        if (loader != null) {
            tag.putUUID(NBT_LOADER, loader);
        }
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag itemsUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        items.clearContent();
        com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag.getCompound(NBT_ITEMS), items.getItems(), registries, itemsUnread);
        lastSample = sample().copy();
        progress = tag.getInt(NBT_PROGRESS);
        loader = tag.hasUUID(NBT_LOADER) ? tag.getUUID(NBT_LOADER) : null;
        supplied = tag.getBoolean(NBT_SUPPLIED);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        var tag = super.getUpdateTag(registries);
        tag.put(NBT_ITEMS, ContainerHelper.saveAllItems(new CompoundTag(), items.getItems(), true, registries));
        tag.putInt(NBT_PROGRESS, progress);
        tag.putBoolean(NBT_SUPPLIED, supplied);
        return tag;
    }

    // The slots ride on the dropped item (minecraft:container, copied by its loot table) instead of spilling.
    // Work in progress is not kept.
    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);
        // Removed-mod entries ride along in the dropped item and come back when it is placed (UnreadItems.carry).
        com.blib.api.common.inventory.v1.UnreadItems.carry(components, java.util.Map.of("itemsUnread", itemsUnread));
        com.human.common.gameplay.storage.KeptContents.collect(components, items);
    }

    @Override
    protected void applyImplicitComponents(net.minecraft.world.level.block.entity.BlockEntity.@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        com.blib.api.common.inventory.v1.UnreadItems.restore(
            input.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA),
            "itemsUnread",
            itemsUnread
        );
        com.human.common.gameplay.storage.KeptContents.apply(input.get(net.minecraft.core.component.DataComponents.CONTAINER), items);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(@NotNull net.minecraft.nbt.CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove(NBT_ITEMS);
    }

    /** Placed by a structure: the saved loader is whoever built it, so it is cleared. */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        super.onStructurePlaced(mirror, rotation);
        loader = null;
        setChanged();
    }
}
