package com.human.neoforge.storage;

import com.human.Human;
import com.human.common.registry.init.HumanCrates;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

/**
 * NeoForge item access for avp_human's item-holding block entities; NeoForge exposes nothing unregistered, unlike
 * Fabric's transfer API. A {@link WorldlyContainer} (the machines) is wrapped per side with its own face rules, and
 * gives nothing unsided; a plain {@link Container} is offered whole; the fabricator, cosmetic crafter and quarry
 * terminal offer their pipe ports (PortViews). Every avp_human block entity type is covered automatically.
 */
public final class NeoForgeContainerItemHandlers {

    private NeoForgeContainerItemHandlers() {}

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void register(RegisterCapabilitiesEvent event) {
        registerPorts(event);
        var crate = HumanCrates.CRATE_BLOCK_ENTITY.get();
        for (var type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            var key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);
            if (key == null || !Human.MOD_ID.equals(key.getNamespace()) || type == crate) {
                continue;
            }
            event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                (BlockEntityType) type,
                (blockEntity, side) -> handlerFor((BlockEntity) blockEntity, (net.minecraft.core.Direction) side)
            );
        }
    }

    /**
     * The fabricator, cosmetic crafter and quarry terminal are not containers: their item ports are PortViews, the same
     * ports our pipes use, registered per block.
     */
    private static void registerPorts(RegisterCapabilitiesEvent event) {
        var blocks = new java.util.ArrayList<net.minecraft.world.level.block.Block>();
        for (var block : BuiltInRegistries.BLOCK) {
            var key = BuiltInRegistries.BLOCK.getKey(block);
            if (Human.MOD_ID.equals(key.getNamespace()) && com.human.common.gameplay.item.pipe.PortViews.handles(block)) {
                blocks.add(block);
            }
        }
        if (blocks.isEmpty()) {
            return;
        }
        event.registerBlock(
            Capabilities.ItemHandler.BLOCK,
            (level, pos, state, blockEntity, side) -> {
                var view = com.human.common.gameplay.item.pipe.PortViews.view(level, pos, state, side);
                return view == null ? null : new SidedInvWrapper(view, side);
            },
            blocks.toArray(net.minecraft.world.level.block.Block[]::new)
        );
    }

    private static net.neoforged.neoforge.items.IItemHandler handlerFor(BlockEntity blockEntity, net.minecraft.core.Direction side) {
        if (blockEntity instanceof WorldlyContainer worldly) {
            return side == null ? null : new SidedInvWrapper(worldly, side);
        }
        if (blockEntity instanceof Container container) {
            return new InvWrapper(container);
        }
        return null;
    }
}
