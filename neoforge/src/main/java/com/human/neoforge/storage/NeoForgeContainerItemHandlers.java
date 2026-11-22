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
 * NeoForge item access for avp_human's item-holding block entities - the electric machines, workstations, fabricator,
 * lockers, ammo and lead chests, and anything added later.
 * <p>
 * ⚠ Nov 1 (tester: "the electric press won't accept jungle logs from an exporter but allows an importer to take the
 * latex"): on NeoForge no avp_human machine registered an ITEM capability - only a fluid one, which is why Refined
 * Storage could pull latex from the press's tank but never put logs in. Fabric's transfer API exposes any container
 * block entity on its own; NeoForge exposes nothing that is not registered. This gives NeoForge the same:
 * </p>
 * <ul>
 * <li>a {@link WorldlyContainer} (the machines) is wrapped per SIDE, so it answers with its own rules - what each
 * face's port allows, the filter, the recipe check, outputs only - exactly as its {@code canPlaceItemThroughFace} /
 * {@code canTakeItemThroughFace} say. Asked with no side, it gives nothing: unsided, every slot would be open, and the
 * machines never expose their fill or upgrade slots;</li>
 * <li>a plain {@link Container} (lockers, chests, the fabricator) is offered whole, as Fabric does;</li>
 * <li>the fabricator, cosmetic crafter and quarry terminal - not containers - offer exactly their pipe ports
 * (PortViews);</li>
 * <li>anything else - the crate (its own handler), gene machines, cosmetics - gets nothing from here.</li>
 * </ul>
 * Every avp_human block entity type is covered, so a new item-holding block needs nothing added here.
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
     * ports our own pipes use, registered per BLOCK (a port can be on a block without the block entity).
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
