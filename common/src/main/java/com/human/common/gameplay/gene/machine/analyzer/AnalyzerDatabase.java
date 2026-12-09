package com.human.common.gameplay.gene.machine.analyzer;

import com.human.Human;
import com.human.common.gameplay.gene.AdvancedGenes;
import com.human.common.gameplay.gene.GeneDefects;
import com.human.common.gameplay.gene.GeneModifierKey;
import com.human.common.gameplay.gene.GeneOperationType;
import com.human.common.gameplay.gene.GeneRegistry;
import com.human.common.gameplay.gene.Genes;
import com.human.common.gameplay.gene.LootGenes;
import com.human.common.gameplay.gene.discovery.GeneDiscoveries;
import com.human.common.gameplay.harvest.HarvestGenes;
import com.human.common.gameplay.harvest.HarvestProductGenes;
import com.human.common.gameplay.harvest.HarvestProducts;
import com.human.common.gameplay.item.SyringeItem;
import com.human.common.network.packet.S2CAnalyzerDatabasePayload;
import com.human.common.registry.GeneBonusDataRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The Gene Analyzer's database, sent when a player opens one: every loaded gene (kind, cap, who it applies to,
 * mutation recipe), every species with its genes and biomes, and this player's draw counts. Not discoveries: the
 * client has those and only turns ids it knows into names. Tab-separated lines, {@link #CHUNK} characters per
 * payload: {@code G id kind cap op who category recipe replaces}, {@code S id biomes draws},
 * {@code D species gene value}.
 */
public final class AnalyzerDatabase {

    public static final int CHUNK = 30000;

    /** Biomes listed per species. */
    private static final int MAX_BIOMES = 3;

    private AnalyzerDatabase() {}

    public static void send(ServerPlayer player) {
        var text = build(player);
        var parts = Math.max(1, (text.length() + CHUNK - 1) / CHUNK);
        for (int part = 0; part < parts; part++) {
            var chunk = text.substring(part * CHUNK, Math.min(text.length(), (part + 1) * CHUNK));
            Human.MOD.networking().sendToClient(player, new S2CAnalyzerDatabasePayload(part, parts, chunk));
        }
    }

    static String build(ServerPlayer player) {
        var out = new StringBuilder();
        var lootGenes = new LinkedHashSet<ResourceLocation>();

        // Species and their genes: every species, not only those with a gene file. Loot and harvest-product genes come
        // from the mob itself (loot table, harvest_products), worked out the same way a draw does.
        var all = GeneBonusDataRegistry.all();
        var biomes = biomesBySpecies(player);
        var draws = player.getServer() == null
            ? Map.<String, Integer>of()
            : GeneDiscoveries.get(player.getServer()).drawsOf(player.getUUID());
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            var data = all.get(type);
            var extra = drawnFromTheMob(player, type, data);
            if (data == null && extra.isEmpty()) {
                continue;
            }
            var typeId = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            var spawns = biomes.getOrDefault(type, List.of());
            out.append("S\t")
                .append(typeId)
                .append('\t')
                .append(String.join(",", spawns))
                .append('\t')
                .append(draws.getOrDefault(typeId, 0))
                .append('\n');
            var listed = new LinkedHashSet<ResourceLocation>();
            if (data != null) {
                for (var gene : data.entrySet()) {
                    var geneId = gene.getKey().resourceLocation();
                    listed.add(geneId);
                    out.append("D\t").append(typeId).append('\t').append(geneId).append('\t').append(gene.getValue()).append('\n');
                    var resolved = GeneRegistry.getValueOrNull(geneId);
                    if (resolved != null && LootGenes.isLootGene(resolved)) {
                        lootGenes.add(geneId);
                    }
                }
            }
            for (var gene : extra.entrySet()) {
                if (!listed.add(gene.getKey())) {
                    continue;
                }
                out.append("D\t").append(typeId).append('\t').append(gene.getKey()).append('\t').append(gene.getValue()).append('\n');
            }
        }

        // Genes this player already discovered always resolve, so one whose source changed (datapack edit, removed mob)
        // stays in the catalogue.
        if (player.getServer() != null) {
            for (var known : GeneDiscoveries.get(player.getServer()).genesOf(player.getUUID())) {
                var id = ResourceLocation.tryParse(known);
                if (id != null) {
                    GeneRegistry.getValueOrNull(id);
                }
            }
        }

        // The catalogue: every registered gene but integrity, plus the loot genes species carry.
        for (var spec : Genes.specs().entrySet()) {
            var gene = spec.getKey();
            if (gene == Genes.GENETIC_INTEGRITY) {
                continue;
            }
            var definition = AdvancedGenes.definition(gene);
            String kind;
            if (definition != null) {
                kind = "MUTATION";
            } else if (GeneDefects.all().contains(gene)) {
                kind = "DEFECT";
            } else if (spec.getValue().category() == Genes.Category.HARVEST) {
                kind = "HARVEST";
            } else if (spec.getValue().category() == Genes.Category.LOOT) {
                kind = "LOOT";
            } else {
                kind = "BASE";
            }
            var recipe = new ArrayList<String>();
            if (definition != null) {
                definition.recipe().forEach(part -> recipe.add(part.id().toString()));
            }
            out.append("G\t")
                .append(gene.id())
                .append('\t')
                .append(kind)
                .append('\t')
                .append(spec.getValue().cap())
                .append('\t')
                .append(spec.getValue().operation().name())
                .append('\t')
                .append(spec.getValue().who().name())
                .append('\t')
                .append(definition == null ? "" : definition.category().name())
                .append('\t')
                .append(String.join(",", recipe))
                .append('\t')
                .append(definition == null || definition.replaces() == null ? "" : definition.replaces().id().toString())
                .append('\n');
        }
        for (var id : lootGenes) {
            var gene = GeneRegistry.getValueOrNull(id);
            if (gene == null || Genes.spec(gene) != null) {
                continue;
            }
            out.append("G\t").append(id).append("\tLOOT\t").append(Genes.cap(gene)).append("\tADDITIVE\tALL\t\t\t\n");
        }
        return out.toString();
    }

    /**
     * The loot and harvest-product genes a draw from this species gives, with the dose per draw, by SyringeItem's
     * rules. Registers each gene so the catalogue has it.
     */
    private static Map<ResourceLocation, Double> drawnFromTheMob(
        ServerPlayer player,
        EntityType<?> type,
        Map<GeneModifierKey, Double> data
    ) {
        if (!LootGenes.canDonate(type)) {
            return Map.of();
        }
        var out = new LinkedHashMap<ResourceLocation, Double>();
        for (var item : LootGenes.possibleDrops(player.serverLevel(), type)) {
            out.put(LootGenes.geneFor(item).id(), LootGenes.DOSE);
        }
        for (var tool : HarvestGenes.Tool.values()) {
            if (HarvestProductGenes.name(tool) == null) {
                continue;
            }
            var product = HarvestProducts.productFor(type, tool);
            var item = product == null ? null : product.resolve();
            if (item == null) {
                continue;
            }
            var speciesDose = data == null ? 0.0 : data.getOrDefault(new GeneModifierKey(tool.gene.id(), GeneOperationType.ADDITIVE), 0.0);
            if (speciesDose <= 0.0 && !HarvestProducts.listedInFile(type, tool)) {
                continue;
            }
            var dose = speciesDose > 0.0 ? speciesDose : SyringeItem.HARVEST_PRODUCT_DOSE;
            if (speciesDose <= 0.0) {
                out.put(tool.gene.id(), dose);
            }
            out.put(HarvestProductGenes.geneFor(tool, item).id(), dose);
        }
        return out;
    }

    /** Where each species spawns naturally: a few biome translation keys, from the biome registry's spawn lists. */
    private static Map<EntityType<?>, List<String>> biomesBySpecies(ServerPlayer player) {
        var result = new HashMap<EntityType<?>, List<String>>();
        var registry = player.serverLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var entry : registry.entrySet()) {
            var key = "biome." + entry.getKey().location().getNamespace() + "." + entry.getKey().location().getPath();
            var settings = entry.getValue().getMobSettings();
            for (var category : MobCategory.values()) {
                for (var spawn : settings.getMobs(category).unwrap()) {
                    var list = result.computeIfAbsent(spawn.type, t -> new ArrayList<>());
                    if (list.size() < MAX_BIOMES && !list.contains(key)) {
                        list.add(key);
                    }
                }
            }
        }
        return result;
    }

    static String upper(String text) {
        return text.toUpperCase(Locale.ROOT);
    }
}
