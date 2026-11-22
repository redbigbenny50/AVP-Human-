package com.human.common.gameplay.harvest;

import com.human.HumanResources;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * What a mob gives when it is brushed, sheared, milked or bowl-fed ([stated] Nov 13).
 * <h2>DATA FIRST</h2> Any data pack, mod or KubeJS script can say what a mob gives, in
 * {@code data/<namespace>/harvest_products/<name>.json} - see {@code README.txt} beside the shipped files:
 *
 * <pre>
 * { "entity": "somemod:yeti",                 (one mob, a list, or "#tag")
 *   "shear": { "item": "somemod:yeti_fur", "count": [1, 3] },
 *   "brush": { "item": "minecraft:snowball" },
 *   "bowl": "suspicious",                      (a random suspicious stew)
 *   "milk": "none" }                           ("none" turns a tool off for this mob)
 * </pre>
 *
 * A file always beats the defaults. Listing a product also makes the mob DONATE it: a syringe draw takes the tool's
 * action gene and a product gene for it, even from a modded mob with no gene data of its own.
 * <h2>THE DEFAULTS</h2> For a mob no file mentions:
 * <ul>
 * <li>shears - wool from anything in {@code #avp_human:harvest/fluffy} (sheep, llamas, goats and the like), leather
 * from everything else (hide, skin, players and humanoids);</li>
 * <li>bowl - mushroom stew from passive animals, a random suspicious stew from anything else;</li>
 * <li>brush and bucket - nothing (brushing comes from files; buckets keep their substance genes).</li>
 * </ul>
 * Rabbits (their own hide, rabbit stew) and armadillos (scutes) are shipped as files.
 */
public final class HarvestProducts {

    public static final TagKey<EntityType<?>> FLUFFY = TagKey.create(Registries.ENTITY_TYPE, HumanResources.location("harvest/fluffy"));

    /** One product: an item (or the first item in a tag) and a count range, or a random suspicious stew. */
    public record Product(
        @Nullable Item item,
        @Nullable TagKey<Item> tag,
        int min,
        int max,
        boolean suspicious
    ) {

        public static Product of(Item item, int min, int max) {
            return new Product(item, null, min, max, false);
        }

        public static final Product SUSPICIOUS_STEW = new Product(Items.SUSPICIOUS_STEW, null, 1, 1, true);

        /** The item this product gives - for a tag, its first item. Null when the tag is empty. */
        public @Nullable Item resolve() {
            if (item != null) {
                return item;
            }
            if (tag == null) {
                return null;
            }
            var members = BuiltInRegistries.ITEM.getTag(tag);
            return members.isEmpty() || members.get().size() == 0 ? null : members.get().get(0).value();
        }

        public ItemStack roll(RandomSource random) {
            var resolved = resolve();
            if (resolved == null) {
                return ItemStack.EMPTY;
            }
            var count = min >= max ? min : min + random.nextInt(max - min + 1);
            return HarvestGenes.finish(new ItemStack(resolved, Math.max(1, count)), random);
        }
    }

    /**
     * One file's say: which mobs (ids and tags) and, per tool, a product - or an empty Optional for "none".
     */
    public record Rule(
        ResourceLocation file,
        int priority,
        List<ResourceLocation> entities,
        List<TagKey<EntityType<?>>> entityTags,
        List<TagKey<EntityType<?>>> required,
        Map<HarvestGenes.Tool, Optional<Product>> products
    ) {

        /** Named by {@code entity} (an id or any of its tags) AND in every {@code require} tag. */
        boolean covers(EntityType<?> type) {
            for (var tag : required) {
                if (!type.is(tag)) {
                    return false;
                }
            }
            if (entities.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type))) {
                return true;
            }
            for (var tag : entityTags) {
                if (type.is(tag)) {
                    return true;
                }
            }
            return false;
        }
    }

    private static volatile List<Rule> rules = List.of();

    /** Per mob type, what its files say per tool (later files win). Rebuilt after a reload or a tag update. */
    private static final Map<EntityType<?>, Map<HarvestGenes.Tool, Optional<Product>>> FILE_CACHE = new ConcurrentHashMap<>();

    private HarvestProducts() {}

    /** Called by the reload listener (another package). */
    public static void setRulesFromLoader(List<Rule> loaded) {
        setRules(loaded);
    }

    static void setRules(List<Rule> loaded) {
        // Applied low to high, so for each tool the highest priority wins; equal priorities go by file name - never by
        // the order files happened to load in.
        var sorted = new java.util.ArrayList<>(loaded);
        sorted.sort(java.util.Comparator.comparingInt(Rule::priority).thenComparing(rule -> rule.file().toString()));
        rules = List.copyOf(sorted);
        FILE_CACHE.clear();
    }

    public static void clearCache() {
        FILE_CACHE.clear();
    }

    public static List<Rule> rules() {
        return rules;
    }

    private static Map<HarvestGenes.Tool, Optional<Product>> fileProducts(EntityType<?> type) {
        return FILE_CACHE.computeIfAbsent(type, $ -> {
            var map = new EnumMap<HarvestGenes.Tool, Optional<Product>>(HarvestGenes.Tool.class);
            for (var rule : rules) {
                if (rule.covers(type)) {
                    map.putAll(rule.products());
                }
            }
            return map;
        });
    }

    /** Whether a file names a (non-"none") product for this mob and tool - such a mob donates it. */
    public static boolean listedInFile(EntityType<?> type, HarvestGenes.Tool tool) {
        var said = fileProducts(type).get(tool);
        return said != null && said.isPresent();
    }

    /** What this mob type gives for a tool: its file's product, else the default. Null = nothing. */
    public static @Nullable Product productFor(EntityType<?> type, HarvestGenes.Tool tool) {
        var said = fileProducts(type).get(tool);
        if (said != null) {
            return said.orElse(null);
        }
        return defaultFor(type, tool);
    }

    /**
     * Every mob worth listing and what it gives, for the recipe viewers (sent with HarvestTableRecipe): each tool a
     * mob's harvest_products file names, and each tool a species naturally carries the action gene for (its default
     * product). Buckets list only file products - substances have their own rows. Undead are left out: they carry no
     * genes.
     */
    public static List<HarvestTableRecipe.Entry> listing() {
        var rows = new java.util.ArrayList<HarvestTableRecipe.Entry>();

        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            if (type.is(net.minecraft.tags.EntityTypeTags.UNDEAD)) {
                continue;
            }

            var species = com.human.common.registry.GeneBonusDataRegistry.getOrDefault(type);

            for (var tool : HarvestGenes.Tool.values()) {
                var name = HarvestProductGenes.name(tool);
                if (name == null) {
                    continue;
                }
                var natural = tool != HarvestGenes.Tool.BUCKET
                    && species.getOrDefault(
                        new com.human.common.gameplay.gene.GeneModifierKey(
                            tool.gene.id(),
                            com.human.common.gameplay.gene.GeneOperationType.ADDITIVE
                        ),
                        0.0
                    ) > 0.0;
                if (!natural && !listedInFile(type, tool)) {
                    continue;
                }
                var product = productFor(type, tool);
                var item = product == null ? null : product.resolve();
                if (item == null) {
                    continue;
                }
                rows.add(
                    new HarvestTableRecipe.Entry(
                        BuiltInRegistries.ENTITY_TYPE.getKey(type),
                        name,
                        BuiltInRegistries.ITEM.getKey(item),
                        product.min(),
                        product.max()
                    )
                );
            }
        }

        return rows;
    }

    private static @Nullable Product defaultFor(EntityType<?> type, HarvestGenes.Tool tool) {
        return switch (tool) {
            case SHEARS -> type.is(FLUFFY) ? Product.of(Items.WHITE_WOOL, 1, 2) : Product.of(Items.LEATHER, 1, 2);
            case BOWL -> isPassive(type) ? Product.of(Items.MUSHROOM_STEW, 1, 1) : Product.SUSPICIOUS_STEW;
            case BRUSH, BUCKET, EGGS -> null;
        };
    }

    /** Passive animals by the game's own spawn categories. */
    private static boolean isPassive(EntityType<?> type) {
        var category = type.getCategory();
        return category == MobCategory.CREATURE
            || category == MobCategory.AMBIENT
            || category == MobCategory.WATER_CREATURE
            || category == MobCategory.WATER_AMBIENT
            || category == MobCategory.UNDERGROUND_WATER_CREATURE
            || category == MobCategory.AXOLOTLS;
    }
}
