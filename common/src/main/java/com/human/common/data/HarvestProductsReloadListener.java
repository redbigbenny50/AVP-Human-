package com.human.common.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.human.Human;
import com.human.common.gameplay.harvest.HarvestGenes;
import com.human.common.gameplay.harvest.HarvestProductGenes;
import com.human.common.gameplay.harvest.HarvestProducts;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Loads {@code data/<namespace>/harvest_products/*.json} ([stated] Nov 13) - see HarvestProducts for the format. A bad
 * file or a bad entry is logged and skipped; it never stops the reload or the other files.
 */
public class HarvestProductsReloadListener extends SimpleJsonResourceReloadListener {

    public static final String DIRECTORY_NAME = "harvest_products";

    private static final Gson GSON = new GsonBuilder().create();

    public HarvestProductsReloadListener() {
        super(GSON, DIRECTORY_NAME);
    }

    @Override
    protected void apply(
        @NotNull Map<ResourceLocation, JsonElement> files,
        @NotNull ResourceManager manager,
        @NotNull ProfilerFiller profiler
    ) {
        var rules = new ArrayList<HarvestProducts.Rule>();

        for (var file : files.entrySet()) {
            try {
                rules.add(parse(file.getKey(), file.getValue().getAsJsonObject()));
            } catch (RuntimeException exception) {
                Human.LOGGER.error("Skipped harvest products file {}: {}", file.getKey(), exception.getMessage());
            }
        }

        HarvestProducts.setRulesFromLoader(rules);
        Human.LOGGER.info("Loaded {} harvest products file(s)", rules.size());
    }

    private static HarvestProducts.Rule parse(ResourceLocation file, JsonObject json) {
        var ids = new ArrayList<ResourceLocation>();
        var tags = new ArrayList<TagKey<EntityType<?>>>();
        var entity = json.get("entity");

        if (entity == null) {
            throw new IllegalArgumentException("missing \"entity\"");
        }

        var names = new ArrayList<String>();
        if (entity.isJsonArray()) {
            entity.getAsJsonArray().forEach(element -> names.add(element.getAsString()));
        } else {
            names.add(entity.getAsString());
        }

        for (var name : names) {
            if (name.startsWith("#")) {
                tags.add(TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(name.substring(1))));
            } else {
                ids.add(ResourceLocation.parse(name));
            }
        }

        // "require": tags the mob must ALSO be in (an irradiated AND royal xeno); "priority": which file wins.
        var required = new ArrayList<TagKey<EntityType<?>>>();
        if (json.has("require")) {
            for (var element : json.get("require").getAsJsonArray()) {
                var name = element.getAsString();
                required.add(
                    TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.parse(name.startsWith("#") ? name.substring(1) : name))
                );
            }
        }
        var priority = json.has("priority") ? json.get("priority").getAsInt() : 0;

        var products = new EnumMap<HarvestGenes.Tool, Optional<HarvestProducts.Product>>(HarvestGenes.Tool.class);

        for (var tool : HarvestGenes.Tool.values()) {
            var key = HarvestProductGenes.name(tool);
            if (key == null || !json.has(key)) {
                continue;
            }
            products.put(tool, product(json.get(key), tool));
        }

        return new HarvestProducts.Rule(file, priority, List.copyOf(ids), List.copyOf(tags), List.copyOf(required), Map.copyOf(products));
    }

    private static Optional<HarvestProducts.Product> product(JsonElement element, HarvestGenes.Tool tool) {
        if (element.isJsonPrimitive()) {
            var word = element.getAsString();
            if (word.equals("none")) {
                return Optional.empty();
            }
            if (word.equals("suspicious") && tool == HarvestGenes.Tool.BOWL) {
                return Optional.of(HarvestProducts.Product.SUSPICIOUS_STEW);
            }
            return Optional.of(item(word, 1, 1));
        }

        var object = element.getAsJsonObject();
        var min = 1;
        var max = 1;

        if (object.has("count")) {
            var count = object.get("count");
            if (count.isJsonArray()) {
                min = count.getAsJsonArray().get(0).getAsInt();
                max = count.getAsJsonArray().get(1).getAsInt();
            } else {
                min = max = count.getAsInt();
            }
        }

        return Optional.of(item(object.get("item").getAsString(), min, max));
    }

    private static HarvestProducts.Product item(String name, int min, int max) {
        if (name.startsWith("#")) {
            var tag = TagKey.create(Registries.ITEM, ResourceLocation.parse(name.substring(1)));
            return new HarvestProducts.Product(null, tag, min, Math.max(min, max), false);
        }
        var id = ResourceLocation.parse(name);
        if (!BuiltInRegistries.ITEM.containsKey(id)) {
            throw new IllegalArgumentException("unknown item " + id);
        }
        return new HarvestProducts.Product(BuiltInRegistries.ITEM.get(id), null, min, Math.max(min, max), false);
    }
}
