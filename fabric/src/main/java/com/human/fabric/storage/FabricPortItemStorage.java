package com.human.fabric.storage;

import com.human.Human;
import com.human.common.gameplay.item.pipe.PortViews;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Nov 1 - Fabric item storage for the fabricator, cosmetic crafter and quarry terminal: their pipe ports (PortViews),
 * so other mods' item transport reaches them as our own pipes do.
 * <p>
 * Every other avp_human item block is a container, and Fabric's transfer API already exposes those itself - its
 * ItemStorage registers a fallback that wraps any container block entity in InventoryStorage.of(container, side), read
 * from fabric-transfer-api-v1 0.116.6 - so nothing else is registered here. InventoryStorage handles Fabric's
 * transaction rollback by snapshotting the container's slots, so no item is duplicated or lost.
 * </p>
 */
public final class FabricPortItemStorage {

    private FabricPortItemStorage() {}

    public static void register() {
        var blocks = new java.util.ArrayList<Block>();
        for (var block : BuiltInRegistries.BLOCK) {
            if (Human.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace()) && PortViews.handles(block)) {
                blocks.add(block);
            }
        }
        if (blocks.isEmpty()) {
            return;
        }
        ItemStorage.SIDED.registerForBlocks(
            (level, pos, state, blockEntity, side) -> {
                var view = PortViews.view(level, pos, state, side);
                return view == null ? null : InventoryStorage.of(view, side);
            },
            blocks.toArray(Block[]::new)
        );
    }
}
