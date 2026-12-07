package com.human.common.gameplay.gene;

import com.google.gson.JsonElement;
import com.human.HumanResources;
import com.human.common.model.GeneCarrier;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Loot genes (team-reviewed design, Oct 25/26): every mob's drops become genes automatically, one gene per item, read
 * from its loot table. A carrier drops extra of that item whenever it dies, on any death - no player kill needed.
 * <ul>
 * <li><b>Dose:</b> one draw gives +10% (0.1) to each loot gene. Each whole 1.0 is one guaranteed extra drop, the
 * remainder a chance at one more, capped at 3 extra per death (cap 3.0).</li>
 * <li><b>Cooked:</b> a food drop comes out cooked if the carrier dies on fire, as vanilla does.</li>
 * <li><b>Never a gene:</b> anything with durability, anything that stacks to 1, ingots / nuggets / gems / ores / raw
 * metals / dusts / arrows, anything Uncommon or rarer, any mob head, and the {@link #NO_LOOT_GENE} tag (jelly, plated
 * chitin, the elder guardian's sponge and trim, the warden's catalyst, and every piece of yautja gear - shards, scrap,
 * shurikens, darts, pellets, nets, grenades, cores). A carrier that already holds a gene for an item blocked later
 * drops nothing extra for it. {@link #LOOT_GENE_ALLOWED} lets a wrongly blocked item through. Bosses carry no genes at
 * all.</li>
 * </ul>
 * Genes are made on demand and named after their item, so modded mobs and items work with no data written.
 */
public final class LootGenes {

    public static final double DOSE = 0.1;

    public static final double CAP = 3.0;

    public static final int MAX_EXTRA_PER_DEATH = 3;

    /** How many times a donor's loot table is rolled to find everything it can drop. */
    private static final int SCAN_ROLLS = 48;

    private static final String PATH_PREFIX = "loot/";

    private static final String LOOT_NAMESPACE = HumanResources.location("loot").getNamespace();

    public static final TagKey<Item> NO_LOOT_GENE = TagKey.create(Registries.ITEM, HumanResources.location("no_loot_gene"));

    public static final TagKey<Item> LOOT_GENE_ALLOWED = TagKey.create(Registries.ITEM, HumanResources.location("loot_gene_allowed"));

    private static final List<TagKey<Item>> MATERIAL_TAGS = List.of(
        common("ingots"),
        common("nuggets"),
        common("gems"),
        common("ores"),
        common("raw_materials"),
        common("dusts"),
        ItemTags.ARROWS
    );

    private static final Map<ResourceKey<LootTable>, List<Item>> SCAN_CACHE = new ConcurrentHashMap<>();

    /** What each loot table CAN drop, read from its structure (no rolls, no entity). Same reload rule as the scan. */
    private static final Map<ResourceKey<LootTable>, List<Item>> TABLE_CACHE = new ConcurrentHashMap<>();

    /** How deep loot_table references are followed (a sheep's table points at one table per wool colour). */
    private static final int MAX_TABLE_DEPTH = 4;

    /**
     * The loot tables of the session the cache was filled from; a datapack reload replaces it and empties the cache.
     */
    private static @Nullable Object scannedRegistries;

    private LootGenes() {}

    private static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    // ---------------------------------------------------------------- the genes themselves

    public static ResourceLocation idFor(Item item) {
        var itemId = BuiltInRegistries.ITEM.getKey(item);
        return HumanResources.location(PATH_PREFIX + itemId.getNamespace() + "/" + itemId.getPath());
    }

    public static boolean isLootGene(Gene gene) {
        return gene instanceof Gene.Loot;
    }

    /** The loot gene for this item, made and registered the first time it is asked for. */
    public static Gene geneFor(Item item) {
        var id = idFor(item);
        var existing = GeneRegistry.getValueOrNull(id);
        return existing != null ? existing : register(id, BuiltInRegistries.ITEM.getKey(item));
    }

    /**
     * Makes the loot gene an unknown id names, if it is one ({@code avp_human:loot/<namespace>/<path>} for an item that
     * exists). Called by GeneRegistry for ids it has not seen yet. Returns null for anything else.
     */
    static @Nullable Gene resolve(ResourceLocation id) {
        if (!id.getNamespace().equals(LOOT_NAMESPACE) || !id.getPath().startsWith(PATH_PREFIX)) {
            return null;
        }

        var rest = id.getPath().substring(PATH_PREFIX.length());
        var slash = rest.indexOf('/');

        if (slash <= 0) {
            return null;
        }

        var itemId = ResourceLocation.tryBuild(rest.substring(0, slash), rest.substring(slash + 1));

        if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
            return null;
        }

        return register(id, itemId);
    }

    private static synchronized Gene register(ResourceLocation id, ResourceLocation itemId) {
        var existing = GeneRegistry.getRegisteredOrNull(id);

        if (existing != null) {
            return existing;
        }

        var gene = GeneRegistry.register(
            () -> new Gene.Loot(id, itemId, (value, operation) -> Math.clamp(value, 0.0, CAP))
        );
        Genes.putSpec(gene, new Genes.Spec(GeneOperationType.ADDITIVE, CAP, Genes.Who.ALL, Genes.Category.LOOT));
        return gene;
    }

    // ---------------------------------------------------------------- which items count

    /** True when this item may become a loot gene. */
    public static boolean isEligible(ItemStack stack) {
        if (stack.isEmpty() || stack.is(Items.AIR)) {
            return false;
        }

        if (stack.is(LOOT_GENE_ALLOWED)) {
            return true;
        }

        if (stack.is(NO_LOOT_GENE) || stack.isDamageableItem() || stack.getMaxStackSize() <= 1) {
            return false;
        }

        if (stack.getRarity() != Rarity.COMMON) {
            return false;
        }

        for (var tag : MATERIAL_TAGS) {
            if (stack.is(tag)) {
                return false;
            }
        }

        // Any mob head: a placeable block worn in the head slot (vanilla skulls, the xenomorph heads, modded heads).
        var equipable = Equipable.get(stack);
        if (equipable != null && equipable.getEquipmentSlot() == EquipmentSlot.HEAD && stack.getItem() instanceof BlockItem) {
            return false;
        }

        return !stack.is(ItemTags.SKULLS);
    }

    // ---------------------------------------------------------------- reading a donor's loot table

    /** Mobs that carry no genes at all, beyond the vanilla undead tag and the shared boss tag. */
    public static final TagKey<net.minecraft.world.entity.EntityType<?>> NO_GENES = TagKey.create(
        Registries.ENTITY_TYPE,
        HumanResources.location("no_genes")
    );

    private static final TagKey<net.minecraft.world.entity.EntityType<?>> COMMON_BOSSES = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("c", "bosses")
    );

    /** [stated] Undead, constructs, spirits, elementals and bosses carry no genes, loot genes included. */
    public static boolean canDonate(LivingEntity donor) {
        return canDonate(donor.getType());
    }

    /** The same rule by species, for when there is no entity to ask (the Gene Analyzer's catalogue). */
    public static boolean canDonate(net.minecraft.world.entity.EntityType<?> type) {
        return !type.is(net.minecraft.tags.EntityTypeTags.UNDEAD) && !type.is(COMMON_BOSSES) && !type.is(NO_GENES);
    }

    /** Empties both caches when a datapack reload has replaced the loot tables. */
    private static void checkReload(net.minecraft.server.MinecraftServer server) {
        var registries = server.reloadableRegistries();
        if (scannedRegistries != registries) {
            SCAN_CACHE.clear();
            TABLE_CACHE.clear();
            allDrops = null;
            scannedRegistries = registries;
        }
    }

    /**
     * Every eligible item a species' loot table can EVER drop, read from the table itself - every item and tag entry,
     * following loot_table references - with no entity and no rolls. This is what the Gene Analyzer lists, so a mob
     * that has no species data file (any modded mob) still shows its loot genes. It can list more than one draw gives
     * (a sheep's table holds all sixteen wools; a draw only finds that sheep's colour). Cached per loot table until the
     * next datapack reload.
     */
    public static List<Item> possibleDrops(ServerLevel level, net.minecraft.world.entity.EntityType<?> type) {
        var key = type.getDefaultLootTable();
        if (key == null || key == BuiltInLootTables.EMPTY) {
            return List.of();
        }

        checkReload(level.getServer());

        var cached = TABLE_CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        var found = new LinkedHashSet<Item>();
        readTable(level, key, found, new HashSet<>(), 0);
        var result = List.copyOf(found);
        TABLE_CACHE.put(key, result);
        return result;
    }

    /** Every item any mob's loot table can drop (see {@link #isMobDrop}); null until asked for, and after a reload. */
    private static volatile @Nullable Set<Item> allDrops;

    /**
     * Whether ANY mob can drop this item, by the loot gene rules - which is how a specimen jar tells an organic item (a
     * bone, rotten flesh, a feather, leather) from a rock. Dec 6, [stated] "organic items can also go in the specimen
     * jar ... we can use the loot gene system to identify these."
     * <p>
     * Every entity type's loot table is read once ({@link #possibleDrops}, itself kept per table) and the answer kept
     * until the next datapack reload, so asking costs one set lookup. Other mods' mobs and items are covered with no
     * data written. ⚠ Server only: loot tables do not exist on a client.
     * </p>
     * <p>
     * [stated] "reduce any kind of latency if server start does the job then do so": the reading is done when the
     * server has started and again after each datapack reload ({@link #warm}), so no player's click ever pays for it.
     * If it is somehow asked first, it still works - it reads then.
     * </p>
     */
    public static boolean isMobDrop(ServerLevel level, Item item) {
        checkReload(level.getServer());
        var all = allDrops;

        if (all == null) {
            var found = new HashSet<Item>();

            for (var type : BuiltInRegistries.ENTITY_TYPE) {
                found.addAll(possibleDrops(level, type));
            }

            all = Set.copyOf(found);
            allDrops = all;
        }

        return all.contains(item);
    }

    /** The running server, kept only so a datapack reload can be warmed; cleared when it stops. */
    private static @Nullable net.minecraft.server.MinecraftServer warmServer;

    /** Server started: read every mob's drops now, while nobody is waiting on a tick. */
    public static void serverStarted(net.minecraft.server.MinecraftServer server) {
        warmServer = server;
        warm(server);
    }

    public static void serverStopped() {
        warmServer = null;
        allDrops = null;
        SCAN_CACHE.clear();
        TABLE_CACHE.clear();
        scannedRegistries = null;
    }

    /**
     * A datapack reload has put new loot tables in: read them again straight away. ⚠ Tags are also "updated" on a
     * client when it joins, and once before the server has finished starting; neither is a reload of a running server.
     */
    public static void tagsUpdated(boolean fromClientPacket) {
        var server = warmServer;

        if (!fromClientPacket && server != null && server.isSameThread()) {
            warm(server);
        }
    }

    private static void warm(net.minecraft.server.MinecraftServer server) {
        var level = server.overworld();

        if (level != null) {
            isMobDrop(level, Items.AIR);
        }
    }

    private static void readTable(
        ServerLevel level,
        ResourceKey<LootTable> key,
        Set<Item> found,
        Set<ResourceKey<LootTable>> visited,
        int depth
    ) {
        if (depth > MAX_TABLE_DEPTH || !visited.add(key)) {
            return;
        }

        var table = level.getServer().reloadableRegistries().getLootTable(key);
        if (table == LootTable.EMPTY) {
            return;
        }

        JsonElement json;
        try {
            json = LootTable.DIRECT_CODEC
                .encodeStart(level.registryAccess().createSerializationContext(JsonOps.INSTANCE), table)
                .result()
                .orElse(null);
        } catch (RuntimeException e) {
            // A modded entry with no working codec: list what can be listed and move on.
            json = null;
        }

        if (json != null) {
            readElement(level, json, found, visited, depth);
        }
    }

    private static void readElement(
        ServerLevel level,
        JsonElement element,
        Set<Item> found,
        Set<ResourceKey<LootTable>> visited,
        int depth
    ) {
        if (element.isJsonArray()) {
            for (var child : element.getAsJsonArray()) {
                readElement(level, child, found, visited, depth);
            }
            return;
        }

        if (!element.isJsonObject()) {
            return;
        }

        var object = element.getAsJsonObject();
        var type = object.has("type") && object.get("type").isJsonPrimitive() ? object.get("type").getAsString() : "";

        switch (type) {
            case "minecraft:item", "item" -> {
                var id = object.has("name") ? ResourceLocation.tryParse(object.get("name").getAsString()) : null;
                if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                    addIfEligible(BuiltInRegistries.ITEM.get(id), found);
                }
            }
            case "minecraft:tag", "tag" -> {
                var id = object.has("name") ? ResourceLocation.tryParse(object.get("name").getAsString()) : null;
                if (id != null) {
                    for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, id))) {
                        addIfEligible(holder.value(), found);
                    }
                }
            }
            case "minecraft:loot_table", "loot_table" -> {
                var value = object.get("value");
                if (value != null && value.isJsonPrimitive()) {
                    var id = ResourceLocation.tryParse(value.getAsString());
                    if (id != null) {
                        readTable(level, ResourceKey.create(Registries.LOOT_TABLE, id), found, visited, depth + 1);
                    }
                    return;
                }
            }
            default -> {}
        }

        // Pools, entries, alternatives/groups/sequences and inline tables all nest - walk every child.
        for (var child : object.entrySet()) {
            if (!child.getValue().isJsonPrimitive()) {
                readElement(level, child.getValue(), found, visited, depth);
            }
        }
    }

    private static void addIfEligible(Item item, Set<Item> found) {
        if (item != Items.AIR && isEligible(new ItemStack(item))) {
            found.add(item);
        }
    }

    /**
     * Every eligible item the donor's loot table can drop. The table is rolled {@link #SCAN_ROLLS} times as if the
     * drawing player had killed it (so player-kill-only drops are found; loot genes themselves drop on any death).
     * Cached per loot table until the next datapack reload.
     */
    public static List<Item> scan(ServerLevel level, LivingEntity donor, @Nullable Player player) {
        var server = level.getServer();
        var key = donor.getLootTable();

        if (key == null || key == BuiltInLootTables.EMPTY) {
            return List.of();
        }

        checkReload(server);
        var registries = server.reloadableRegistries();

        var cached = SCAN_CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        var table = registries.getLootTable(key);
        var builder = new LootParams.Builder(level)
            .withParameter(LootContextParams.THIS_ENTITY, donor)
            .withParameter(LootContextParams.ORIGIN, donor.position())
            .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
            .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, player)
            .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player);

        if (player != null) {
            builder = builder.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player).withLuck(player.getLuck());
        }

        var params = builder.create(LootContextParamSets.ENTITY);
        var found = new LinkedHashSet<Item>();

        for (var i = 0; i < SCAN_ROLLS; i++) {
            table.getRandomItems(params, stack -> {
                if (isEligible(stack)) {
                    found.add(stack.getItem());
                }
            });
        }

        var result = List.copyOf(new ArrayList<>(found));
        SCAN_CACHE.put(key, result);
        return result;
    }

    // ---------------------------------------------------------------- dropping at death

    /**
     * Drops the extra items a dying carrier's loot genes give. Called from the death-loot path, so it obeys doMobLoot
     * and (on NeoForge) the drops go through the usual living-drops event with everything else.
     */
    public static void dropExtra(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level) || !(entity instanceof GeneCarrier carrier)) {
            return;
        }

        var map = carrier.getOrCreateGeneManager().getGeneContainer().getActiveGeneMap();

        for (var entry : map.getBackingMap().entrySet()) {
            var gene = GeneRegistry.getValueOrNull(entry.getKey().resourceLocation());

            if (!(gene instanceof Gene.Loot loot) || entry.getValue() <= 0) {
                continue;
            }

            var item = BuiltInRegistries.ITEM.get(loot.itemId());

            // An item blocked after the gene was drawn (a filter added later, or a datapack change) drops nothing,
            // so syringes and mobs already carrying it stop handing out gear the moment the filter knows it.
            if (!isEligible(new ItemStack(item))) {
                continue;
            }

            var value = Math.min(entry.getValue(), CAP);
            var whole = (int) value;
            var count = whole + (entity.getRandom().nextDouble() < value - whole ? 1 : 0);
            count = Math.min(count, MAX_EXTRA_PER_DEATH);

            if (count <= 0) {
                continue;
            }

            var stack = new ItemStack(item, count);

            if (entity.isOnFire() && stack.has(DataComponents.FOOD)) {
                stack = cooked(level, stack);
            }

            entity.spawnAtLocation(stack);
        }
    }

    private static ItemStack cooked(ServerLevel level, ItemStack raw) {
        return level.getRecipeManager()
            .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(raw), level)
            .map(holder -> holder.value().getResultItem(level.registryAccess()).copyWithCount(raw.getCount()))
            .filter(result -> !result.isEmpty())
            .orElse(raw);
    }
}
