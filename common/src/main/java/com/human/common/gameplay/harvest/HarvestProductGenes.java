package com.human.common.gameplay.harvest;

import com.human.HumanResources;
import com.human.common.gameplay.entity.manager.GeneContainer;
import com.human.common.gameplay.gene.Gene;
import com.human.common.gameplay.gene.GeneOperationType;
import com.human.common.gameplay.gene.GeneRegistry;
import com.human.common.gameplay.gene.Genes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Harvest PRODUCT genes ([stated] Nov 13): "what this carrier gives" for one tool, so an armadillo's brushing travels
 * to a pig as Brushable + "brushes scutes". One gene per tool and item -
 * {@code avp_human:product/<tool>/<namespace>/<item>} - made the first time its id is seen, exactly like loot genes, so
 * any mod's item works with no registration. They are HARVEST genes: active straight away when injected, and they
 * concentrate when both parents carry them.
 */
public final class HarvestProductGenes {

    private static final String PATH_PREFIX = "product/";

    private HarvestProductGenes() {}

    /** The tool's name in ids and files, or null for a tool with no products (egg-laying). */
    public static @Nullable String name(HarvestGenes.Tool tool) {
        return switch (tool) {
            case BRUSH -> "brush";
            case SHEARS -> "shear";
            case BOWL -> "bowl";
            case BUCKET -> "milk";
            case EGGS -> null;
        };
    }

    public static @Nullable HarvestGenes.Tool toolNamed(String name) {
        for (var tool : HarvestGenes.Tool.values()) {
            if (name.equals(name(tool))) {
                return tool;
            }
        }
        return null;
    }

    public static ResourceLocation idFor(HarvestGenes.Tool tool, Item item) {
        var itemId = BuiltInRegistries.ITEM.getKey(item);
        return HumanResources.location(PATH_PREFIX + name(tool) + "/" + itemId.getNamespace() + "/" + itemId.getPath());
    }

    public static Gene geneFor(HarvestGenes.Tool tool, Item item) {
        var gene = GeneRegistry.getValueOrNull(idFor(tool, item));
        if (gene == null) {
            throw new IllegalStateException("No product gene for " + tool + " / " + item);
        }
        return gene;
    }

    /** Makes the product gene an unknown id names, if it is one. Called by GeneRegistry; null for anything else. */
    public static @Nullable Gene resolve(ResourceLocation id) {
        if (!id.getNamespace().equals(HumanResources.location("x").getNamespace()) || !id.getPath().startsWith(PATH_PREFIX)) {
            return null;
        }

        var parts = id.getPath().substring(PATH_PREFIX.length()).split("/", 3);

        if (parts.length != 3 || toolNamed(parts[0]) == null) {
            return null;
        }

        var itemId = ResourceLocation.tryBuild(parts[1], parts[2]);

        if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
            return null;
        }

        return register(id, parts[0], itemId);
    }

    private static synchronized Gene register(ResourceLocation id, String tool, ResourceLocation itemId) {
        var existing = GeneRegistry.getRegisteredOrNullPublic(id);
        if (existing != null) {
            return existing;
        }
        var gene = GeneRegistry.register(() -> new Gene.Product(id, tool, itemId, (value, operation) -> Math.clamp(value, 0.0, 1.0)));
        Genes.putSpec(gene, new Genes.Spec(GeneOperationType.ADDITIVE, 1.0, Genes.Who.ALL, Genes.Category.HARVEST));
        return gene;
    }

    /** The items this carrier's ACTIVE product genes give for a tool, in a stable order. */
    public static List<Item> carried(GeneContainer container, HarvestGenes.Tool tool) {
        var toolName = name(tool);
        var items = new ArrayList<Item>();
        if (toolName == null) {
            return items;
        }
        for (var entry : container.getActiveGeneMap().getBackingMap().entrySet()) {
            if (entry.getValue() <= 0) {
                continue;
            }
            var gene = GeneRegistry.getValueOrNull(entry.getKey().resourceLocation());
            if (gene instanceof Gene.Product product && product.tool().equals(toolName)) {
                var item = BuiltInRegistries.ITEM.get(product.itemId());
                // an item whose mod was removed reads back as air: not a product
                if (item != net.minecraft.world.item.Items.AIR && !items.contains(item)) {
                    items.add(item);
                }
            }
        }
        items.sort(java.util.Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
        return items;
    }
}
