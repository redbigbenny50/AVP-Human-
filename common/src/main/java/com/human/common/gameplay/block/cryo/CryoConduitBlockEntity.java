package com.human.common.gameplay.block.cryo;

import com.human.common.registry.init.HumanBlockEntityTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 7 - [stated] "the facade block ... also needs to be placed on cryoconduits like the other pipes and cables". A
 * covered cryoconduit keeps its BLib facade cover here, exactly as a covered cable does (CableBlockEntity). A bare
 * conduit has no block entity at all, so conduit runs stay as light as before.
 */
public class CryoConduitBlockEntity extends BlockEntity implements com.human.common.gameplay.ship.ShipMoveAware, com.blib.api.common.block.v1.facade.FacadeCoverHolder {

    private final com.blib.api.common.block.v1.facade.FacadeCover facadeCover = new com.blib.api.common.block.v1.facade.FacadeCover();

    public CryoConduitBlockEntity(BlockPos pos, BlockState state) {
        super(HumanBlockEntityTypes.CRYOCONDUIT.get(), pos, state);
    }

    @Override
    public com.blib.api.common.block.v1.facade.FacadeCover getFacadeCover() {
        return facadeCover;
    }

    /** Landed from a ship rotated: the cover turns with the conduit. */
    @Override
    public void onShipMove(com.human.common.gameplay.ship.ShipMove move) {
        if (!move.rotated()) {
            return;
        }

        facadeCover.rotate(move.rotation());
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        facadeCover.save(tag, registries);
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        // The facade cover (and, on a client, a re-mesh when its look changed).
        facadeCover.load(tag, registries, this);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        return saveWithoutMetadata(registries);
    }
}
