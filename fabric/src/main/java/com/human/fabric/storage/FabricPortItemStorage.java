package com.human.fabric.storage;

import com.human.Human;
import com.human.common.gameplay.item.pipe.PortViews;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Fabric item storage for the pipe ports (PortViews) of the fabricator, cosmetic crafter and quarry terminal, so other
 * mods' item transport reaches them as our pipes do. Every other avp_human item block is a container, which Fabric's
 * transfer API already wraps in InventoryStorage (with transaction rollback), so nothing else is registered here.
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
