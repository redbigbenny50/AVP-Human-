package com.human.common.gameplay.uranium;

import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.machine.ElectricMachineKind;
import com.human.common.gameplay.machine.MachineState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * The Uranium Processor. Everything machine-like comes from {@link ElectricMachineBlockEntity}; this adds only the lid,
 * open while anyone has the screen open, shut while the rotor spins. Only the lid syncs, on change, with a marker so
 * {@link #loadAdditional} on the client reads it alone: the shared machine load reloads the inventory, which a client
 * copy must never do.
 */
public class UraniumProcessorBlockEntity extends ElectricMachineBlockEntity {

    private static final String NBT_LID_SYNC = "uraniumProcessorLidSync";

    private static final String NBT_LID = "uraniumProcessorLid";

    /** Server: players with the screen open. */
    private int viewers;

    /** Client: whether the lid should show open. */
    public boolean clientLidOpen;

    public UraniumProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(ElectricMachineKind.URANIUM_PROCESSOR, pos, state);
    }

    /** Called by the machine menu when a player opens the screen (server side; the client menu has no machine). */
    @Override
    public void startOpen(@NotNull Player player) {
        super.startOpen(player);

        if (level != null && !level.isClientSide && !player.isSpectator() && viewers++ == 0) {
            syncLid();
        }
    }

    @Override
    public void stopOpen(@NotNull Player player) {
        super.stopOpen(player);

        if (level != null && !level.isClientSide && !player.isSpectator() && viewers > 0 && --viewers == 0) {
            syncLid();
        }
    }

    /** The lid is open while someone is looking in - but never while the rotor is spinning. */
    public boolean isLidOpen() {
        return viewers > 0 && !isWorkingState();
    }

    private boolean isWorkingState() {
        var state = getBlockState();

        return state.hasProperty(ElectricMachineBlock.STATE) && state.getValue(ElectricMachineBlock.STATE) == MachineState.WORKING;
    }

    private void syncLid() {
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        var tag = new CompoundTag();
        tag.putBoolean(NBT_LID_SYNC, true);
        tag.putBoolean(NBT_LID, viewers > 0);
        return tag;
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        if (tag.getBoolean(NBT_LID_SYNC)) {
            // A client update: the lid only. The working state comes with the block state.
            clientLidOpen = tag.getBoolean(NBT_LID);
            return;
        }

        super.loadAdditional(tag, registries);
    }
}
