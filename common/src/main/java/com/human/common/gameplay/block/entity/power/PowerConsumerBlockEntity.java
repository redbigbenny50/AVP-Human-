package com.human.common.gameplay.block.entity.power;

import com.human.common.gameplay.power.PowerNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base for everything that draws power. Consumers store nothing and take all of a request or none: a machine short of
 * power waits rather than slowing, so a partial offer would be wasted. {@code receivePower} must report what it takes,
 * since the grid bills producers only for that. Power received on tick N is spent on tick N+1 (the grid ticks after
 * block entities); {@code powered} carries it across and is cleared as it is spent.
 */
public abstract class PowerConsumerBlockEntity extends PowerNodeBlockEntity implements PowerNode.PowerConsumer {

    private static final String NBT_FUSE_PANEL = "fusePanel";

    private static final String NBT_FUSE_PANEL_OFFSET = "fusePanelOffset";

    /** Whether the link was read from its offset (true) or from an older save's world position. */
    private boolean fusePanelFromOffset = true;

    /** How often a bound device checks its panel still lists it - cheap, and only while bound. */
    private static final int FUSE_CHECK_INTERVAL = 40;

    private boolean powered;

    /**
     * The fuse panel this device is bound to, or null. While bound it is powered only through the panel; the grid skips
     * it (see PowerGrid) so it can never be paid twice.
     */
    private @org.jetbrains.annotations.Nullable BlockPos fusePanel;

    public PowerConsumerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public abstract void unpoweredTick(
        Level level,
        BlockPos blockPos,
        BlockState blockState
    );

    public abstract void poweredTick(
        Level level,
        BlockPos blockPos,
        BlockState blockState
    );

    @Override
    public void serverTick(Level level, BlockPos blockPos, BlockState blockState) {
        super.serverTick(level, blockPos, blockState);

        // A panel that was broken, or that dropped this device, releases it. An UNLOADED panel keeps it: the device is
        // simply unpowered until the panel's chunk is back, as the grid's loaded-fragment rule has it.
        if (fusePanel != null && level.getGameTime() % FUSE_CHECK_INTERVAL == 0 && level.isLoaded(fusePanel)) {
            if (
                !(level.getBlockEntity(fusePanel) instanceof com.human.common.gameplay.power.fuse.FusePanelBlockEntity panel)
                    || !panel.isBound(blockPos)
                    || !canBindToFusePanel()
            ) {
                setFusePanel(null);
            }
        }

        var hadPower = powered;

        // Spent now, whichever branch runs: the next tick's work needs the next tick's delivery.
        powered = false;

        if (!hadPower) {
            unpoweredTick(level, blockPos, blockState);
            return;
        }

        poweredTick(level, blockPos, blockState);
    }

    @Override
    public long receivePower(long maxAmount) {
        var wanted = getRequestedPower();

        // Nothing asked for means nothing taken: a request can drop to zero between the grid polling and offering.
        if (wanted <= 0L || maxAmount < wanted) {
            return 0L;
        }

        powered = true;

        return wanted;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Fuse panel
    // ------------------------------------------------------------------------------------------------------------

    /** The fuse panel link follows the panel if it moved too; if the panel stayed behind, the link is dropped. */
    @Override
    public void onShipMove(com.human.common.gameplay.ship.ShipMove move) {
        super.onShipMove(move);

        if (fusePanel != null) {
            // Follow the panel from where this block was before the move.
            fusePanel = move.remapLoaded(worldPosition, fusePanel);
            setChanged();
        }
    }

    /**
     * Placed by a structure: the link turns with the structure, so a panel placed with it stays linked. A link saved
     * from an older world position is kept only when that panel was inside the saved structure; a link saved as an
     * offset is always kept, even if the panel was not saved with the structure (then it points at an empty spot and
     * the device stays unpowered until it is bound again).
     */
    @Override
    public void onStructurePlaced(net.minecraft.world.level.block.Mirror mirror, net.minecraft.world.level.block.Rotation rotation) {
        super.onStructurePlaced(mirror, rotation);

        if (fusePanel != null) {
            fusePanel = com.human.common.gameplay.worldgen.structure.StructurePlacement.relink(
                worldPosition,
                fusePanel,
                fusePanelFromOffset,
                mirror,
                rotation
            );
            setChanged();
        }
    }

    public @org.jetbrains.annotations.Nullable BlockPos getFusePanel() {
        return fusePanel;
    }

    public void setFusePanel(@org.jetbrains.annotations.Nullable BlockPos panel) {
        if (java.util.Objects.equals(fusePanel, panel)) {
            return;
        }

        fusePanel = panel == null ? null : panel.immutable();
        setChanged();
    }

    /**
     * Whether this device may be bound to a fuse panel: blocks in the {@code avp_human:fuse_devices} tag bind as they
     * are; machines need a hub chip and override this.
     */
    public boolean canBindToFusePanel() {
        return getBlockState().is(com.human.common.registry.tag.HumanBlockTags.FUSE_DEVICES);
    }

    @Override
    protected void saveAdditional(
        @org.jetbrains.annotations.NotNull net.minecraft.nbt.CompoundTag tag,
        net.minecraft.core.HolderLookup.@org.jetbrains.annotations.NotNull Provider registries
    ) {
        super.saveAdditional(tag, registries);

        if (fusePanel != null) {
            tag.putLong(NBT_FUSE_PANEL, fusePanel.asLong());
            // Also as an offset, so the link survives being copied, pasted or moved.
            com.human.common.gameplay.worldgen.structure.StructurePlacement.writeLink(tag, NBT_FUSE_PANEL_OFFSET, worldPosition, fusePanel);
        }
    }

    @Override
    protected void loadAdditional(
        @org.jetbrains.annotations.NotNull net.minecraft.nbt.CompoundTag tag,
        net.minecraft.core.HolderLookup.@org.jetbrains.annotations.NotNull Provider registries
    ) {
        super.loadAdditional(tag, registries);
        fusePanelFromOffset = tag.contains(NBT_FUSE_PANEL_OFFSET);
        fusePanel = fusePanelFromOffset
            ? com.human.common.gameplay.worldgen.structure.StructurePlacement.readLink(tag, NBT_FUSE_PANEL_OFFSET, worldPosition)
            : tag.contains(NBT_FUSE_PANEL) ? BlockPos.of(tag.getLong(NBT_FUSE_PANEL)) : null;
    }

    /** Whether this block entity was fed on the last grid tick, before its own tick spends it. */
    protected boolean isPowered() {
        return powered;
    }
}
