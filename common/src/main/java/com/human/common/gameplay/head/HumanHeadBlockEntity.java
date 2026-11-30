package com.human.common.gameplay.head;

import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.HumanHeads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 29 - a placed human head: only its look. The look comes from the item when placed and goes back onto the item
 * when broken (the loot table copies the component) or picked.
 */
public class HumanHeadBlockEntity extends BlockEntity {

    private static final String LOOK_TAG = "Look";

    private HumanHeadLook look = HumanHeadLook.DEFAULT;

    public HumanHeadBlockEntity(BlockPos pos, BlockState state) {
        super(HumanHeads.BLOCK_ENTITY.get(), pos, state);
    }

    public HumanHeadLook look() {
        return look;
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);
        HumanHeadLook.CODEC.encodeStart(NbtOps.INSTANCE, look).ifSuccess(encoded -> tag.put(LOOK_TAG, encoded));
    }

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);
        look = tag.contains(LOOK_TAG)
            ? HumanHeadLook.CODEC.parse(NbtOps.INSTANCE, tag.get(LOOK_TAG)).result().orElse(HumanHeadLook.DEFAULT)
            : HumanHeadLook.DEFAULT;
    }

    @Override
    protected void applyImplicitComponents(BlockEntity.@NotNull DataComponentInput input) {
        super.applyImplicitComponents(input);
        look = input.getOrDefault(HumanDataComponents.HUMAN_HEAD_LOOK.get(), HumanHeadLook.DEFAULT);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.@NotNull Builder components) {
        super.collectImplicitComponents(components);
        components.set(HumanDataComponents.HUMAN_HEAD_LOOK.get(), look);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void removeComponentsFromTag(@NotNull CompoundTag tag) {
        tag.remove(LOOK_TAG);
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        // Clients draw the look, so they need it.
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
