package com.human.common.gameplay.cosmetic;

import com.human.common.registry.init.HumanCosmetics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * The block entity of every animated cosmetic piece. Door and fan state live in the block state so they survive relogs;
 * the easing fields here are only the renderer's smoothing. Racks, holotables, storage pieces, armor stands, jars, the
 * old aquarium and the stove keep their own contents here.
 */
public class CosmeticBlockEntity extends BlockEntity {

    /** 0 shut .. 1 fully open, eased toward the OPEN state frame by frame (client only). */
    public float openProgress = Float.NaN;

    /** Current spinner angle, degrees (client only). */
    public float spinAngle;

    /** 0 still .. 1 full speed, so a fan winds up and coasts down instead of snapping (client only). */
    public float spinSpeed;

    /** When this was last drawn, in ticks (game time + partial tick); NaN before the first frame (client only). */
    public double lastDrawn = Double.NaN;

    /** The guns on a rack's mounts; empty for anything that is not a rack. */
    private final NonNullList<ItemStack> items;

    // ------------------------------------------------------------------------------------------------------------
    // Holotable: takes a filled map and projects the map's real terrain in green
    // ------------------------------------------------------------------------------------------------------------

    /** Projection resolution: 64 x 64 columns over the map's area. */
    public static final int HOLO = 64;

    /** A sampled column whose height was never read (its chunk was never loaded): drawn flat. */
    public static final int UNKNOWN = Integer.MIN_VALUE;

    /** How often the table re-reads its map while it holds one (ticks). */
    private static final int HOLO_REFRESH_TICKS = 100;

    private final boolean holotable;

    private ItemStack holoMap = ItemStack.EMPTY;

    /** Surface height of each column (world Y), or UNKNOWN. */
    private final int[] holoHeights = new int[HOLO * HOLO];

    /** 0 = unexplored on the map (not drawn), 1 = land, 2 = water. */
    private final byte[] holoKinds = new byte[HOLO * HOLO];

    private int holoRefreshCooldown;

    /**
     * Client only: what runs each client tick on a running machine piece - its working loop. Set by the client at
     * start-up (as for the powered machines); null on a dedicated server, where this never ticks.
     */
    public static java.util.function.@org.jetbrains.annotations.Nullable Consumer<CosmeticBlockEntity> clientTicker;

    /** Client only: this piece's playing loop sound, or null. */
    public @org.jetbrains.annotations.Nullable Object clientSound;

    /** A storage piece's contents; null for anything else. */
    private final CosmeticStorage.@org.jetbrains.annotations.Nullable Contents storage;

    /**
     * Client only: the wall display's own random tactical map (heights 0..255, 0 = water), built once from its
     * position.
     */
    public byte[] randomMap;

    /** Bumped whenever the projection data changes; the renderer rebuilds its cached arrays only then. */
    public int holoVersion;

    /** Client only: the renderer's cached per-column arrays, and the data version they were built from. */
    public float @org.jetbrains.annotations.Nullable [] clientShade, clientColumns;

    public int clientCacheVersion = -1;

    public CosmeticBlockEntity(BlockPos pos, BlockState state) {
        super(HumanCosmetics.DECOR_BLOCK_ENTITY.get(), pos, state);
        var mounts = state.getBlock() instanceof CosmeticBlock block ? CosmeticModelTables.SLOTS.get(block.design().id()) : null;
        this.items = NonNullList.withSize(mounts == null ? 0 : mounts.length, ItemStack.EMPTY);
        this.holotable = state.getBlock() instanceof CosmeticBlock block && CosmeticBlock.isMapDisplay(block.design());
        this.storage = state.getBlock() instanceof CosmeticBlock block && CosmeticStorage.has(block.design())
            ? new CosmeticStorage.Contents(this, CosmeticStorage.SLOTS.get(block.design()))
            : null;
        java.util.Arrays.fill(holoHeights, UNKNOWN);
        this.holoRefreshCooldown = 1 + (int) (Math.floorMod(pos.asLong() * 31L, (long) HOLO_REFRESH_TICKS));
    }

    public CosmeticStorage.@org.jetbrains.annotations.Nullable Contents storage() {
        // Every way in (opening, breaking) goes through here, so this is the one place a pending loot table is rolled.
        unpackLootTable();
        return storage;
    }

    /**
     * A loot table still waiting to fill this piece's storage, or null. Set {@code LootTable} (and optionally {@code
     * LootTableSeed}) by command or structure; it fills the first time the piece is opened or broken. A seed of 0 rolls
     * fresh loot for every copy. Ignored on pieces with no storage.
     */
    private net.minecraft.resources.@org.jetbrains.annotations.Nullable ResourceKey<net.minecraft.world.level.storage.loot.LootTable> lootTable;

    private long lootTableSeed;

    /** Sets (or clears, with null) the loot table this piece's storage fills from. */
    public void setLootTable(
        net.minecraft.resources.@org.jetbrains.annotations.Nullable ResourceKey<net.minecraft.world.level.storage.loot.LootTable> table,
        long seed
    ) {
        lootTable = table;
        lootTableSeed = seed;
        setChanged();
    }

    /**
     * Rolls the pending table into the storage, once, on the server. Cleared before rolling so the insert cannot come
     * back here; anything that will not fit is dropped.
     */
    private void unpackLootTable() {
        if (lootTable == null || storage == null || !(level instanceof net.minecraft.server.level.ServerLevel server)) {
            return;
        }

        var key = lootTable;
        var seed = lootTableSeed;
        lootTable = null;
        lootTableSeed = 0L;

        var table = server.getServer().reloadableRegistries().getLootTable(key);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(server)
            .withParameter(
                net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                net.minecraft.world.phys.Vec3.atCenterOf(worldPosition)
            )
            .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);

        for (var stack : table.getRandomItems(params, seed)) {
            var left = storage.addItem(stack);

            if (!left.isEmpty()) {
                net.minecraft.world.Containers.dropItemStack(
                    server,
                    worldPosition.getX() + 0.5,
                    worldPosition.getY() + 1.0,
                    worldPosition.getZ() + 0.5,
                    left
                );
            }
        }

        setChanged();
    }

    public boolean isHolotable() {
        return holotable;
    }

    public ItemStack holoMap() {
        return holoMap;
    }

    public int[] holoHeights() {
        return holoHeights;
    }

    public byte[] holoKinds() {
        return holoKinds;
    }

    /** Puts a map on the table (or takes it off with EMPTY) and samples it straight away. */
    public void setHoloMap(ItemStack map) {
        holoMap = map;
        java.util.Arrays.fill(holoHeights, UNKNOWN);
        java.util.Arrays.fill(holoKinds, (byte) 0);

        if (!map.isEmpty() && level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            refreshHolo(serverLevel);
        }

        holoVersion++;
        setChanged();

        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Server tick, holotable only: re-reads the map every {@code HOLO_REFRESH_TICKS} ticks while it holds one. */
    public void serverTick(net.minecraft.server.level.ServerLevel level) {
        if (holoMap.isEmpty() || --holoRefreshCooldown > 0) {
            return;
        }

        holoRefreshCooldown = HOLO_REFRESH_TICKS;

        if (refreshHolo(level)) {
            holoVersion++;
            setChanged();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /**
     * Samples the map's area: explored columns and water from the map's colours, surface heights from the world. Only
     * loaded chunks are read, so this never loads or generates a chunk; unloaded columns keep their last height.
     * Returns whether anything changed.
     */
    private boolean refreshHolo(net.minecraft.server.level.ServerLevel level) {
        var data = net.minecraft.world.item.MapItem.getSavedData(holoMap, level);

        if (data == null) {
            return false;
        }

        var size = 128 << data.scale;
        var originX = data.centerX - size / 2;
        var originZ = data.centerZ - size / 2;
        var changed = false;
        var water = net.minecraft.world.level.material.MapColor.WATER.id;

        for (int j = 0; j < HOLO; j++) {
            for (int i = 0; i < HOLO; i++) {
                var index = j * HOLO + i;
                var colour = (data.colors[(i * 2) + (j * 2) * 128] & 0xFF) >> 2;
                byte kind = colour == 0 ? 0 : (byte) (colour == water ? 2 : 1);
                var x = originX + (int) ((i + 0.5) * size / HOLO);
                var z = originZ + (int) ((j + 0.5) * size / HOLO);
                var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
                var height = chunk == null
                    ? holoHeights[index]
                    : chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);

                if (kind != holoKinds[index] || height != holoHeights[index]) {
                    holoKinds[index] = kind;
                    holoHeights[index] = height;
                    changed = true;
                }
            }
        }

        return changed;
    }

    /** The design and style this block entity draws. */
    public CosmeticBlock block() {
        return (CosmeticBlock) getBlockState().getBlock();
    }

    public boolean hasMounts() {
        return !items.isEmpty();
    }

    /**
     * Whether this design has anything to sync to clients: rack guns, holotable map, armor stand armor, old aquarium
     * fish, jar contents, stove food. Decided by design, not by contents, so taking the last item off is sent too.
     */
    private boolean syncs() {
        var design = block().design();

        return hasMounts()
            || holotable
            || design == CosmeticDesign.ARMOR_STAND
            || design == CosmeticDesign.AQUATIC_TERRARIUM
            // What is in a specimen jar is drawn, and taking it out is sent too
            || design == CosmeticDesign.SPECIMEN_JAR
            // The food on the stove's burners is drawn, so its contents reach the client
            || design == CosmeticDesign.STOVE;
    }

    public NonNullList<ItemStack> items() {
        return items;
    }

    public ItemStack getItem(int mount) {
        return mount >= 0 && mount < items.size() ? items.get(mount) : ItemStack.EMPTY;
    }

    // ---- The armor stand's armor

    /** Head, chest, legs, feet - what is on the armor stand, as worn. Empty on every other design. */
    private final ItemStack[] standArmor = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };

    /**
     * Saved stand armour whose item no longer exists (its mod was removed), kept as saved and written back unchanged so
     * putting the mod back brings it back. Not shown or dropped meanwhile.
     */
    private final net.minecraft.nbt.ListTag unreadStandArmor = new net.minecraft.nbt.ListTag();

    private static final java.util.List<net.minecraft.world.entity.EquipmentSlot> STAND_SLOTS = java.util.List.of(
        net.minecraft.world.entity.EquipmentSlot.HEAD,
        net.minecraft.world.entity.EquipmentSlot.CHEST,
        net.minecraft.world.entity.EquipmentSlot.LEGS,
        net.minecraft.world.entity.EquipmentSlot.FEET
    );

    public ItemStack standArmor(net.minecraft.world.entity.EquipmentSlot slot) {
        int i = STAND_SLOTS.indexOf(slot);
        return i < 0 ? ItemStack.EMPTY : standArmor[i];
    }

    /** Puts a piece in its slot and hands back what was there (EMPTY if nothing). */
    public ItemStack setStandArmor(net.minecraft.world.entity.EquipmentSlot slot, ItemStack stack) {
        int i = STAND_SLOTS.indexOf(slot);
        if (i < 0) {
            return stack;
        }
        var old = standArmor[i];
        standArmor[i] = stack;
        syncToClients();
        return old;
    }

    /** Takes off the top-most piece (head first), or EMPTY when it is bare. */
    public ItemStack takeStandArmor() {
        for (int i = 0; i < standArmor.length; i++) {
            if (!standArmor[i].isEmpty()) {
                var out = standArmor[i];
                standArmor[i] = ItemStack.EMPTY;
                syncToClients();
                return out;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Everything on the stand, for dropping when it breaks. */
    public java.util.List<ItemStack> allStandArmor() {
        return java.util.Arrays.stream(standArmor).filter(s -> !s.isEmpty()).toList();
    }

    // ---- The specimen jar's contents (see CosmeticJarPlants)

    /**
     * What is shown in a specimen jar (a plant or organic item), or null when empty. Only which item: the item used was
     * not consumed, so nothing drops when the jar breaks.
     */
    private net.minecraft.world.item.@org.jetbrains.annotations.Nullable Item jarItem;

    public net.minecraft.world.item.@org.jetbrains.annotations.Nullable Item jarItem() {
        return jarItem;
    }

    /**
     * The saved name of what is in the jar, kept apart from {@link #jarItem} so an item from a missing mod shows empty
     * but is saved back unchanged. Only a player emptying or refilling the jar changes it.
     */
    private @org.jetbrains.annotations.Nullable String jarItemId;

    /** Puts something in the jar, or empties it with null. */
    public void setJarItem(net.minecraft.world.item.@org.jetbrains.annotations.Nullable Item item) {
        jarItem = item;
        jarItemId = item == null ? null : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveJarItem(CompoundTag tag) {
        if (jarItemId != null) {
            tag.putString("JarItem", jarItemId);
        }

        if (jarMob != null) {
            tag.put("JarMob", jarMob.copy());
        }
    }

    /**
     * What clients get: the mob without its "Brain", which only AI uses and can be most of an allay's or frog's save.
     * The world save keeps everything.
     */
    private void syncJarItem(CompoundTag tag) {
        if (jarItemId != null) {
            tag.putString("JarItem", jarItemId);
        }

        if (jarMob != null) {
            var shown = jarMob.copy();
            shown.remove("Brain");
            tag.put("JarMob", shown);
        }
    }

    /**
     * A small mob living in the jar (see {@link JarSpecimens}): its whole saved state, type under "id". Kept exactly as
     * saved even when its mod is missing (the jar then shows empty). Never set together with {@link #jarItem}.
     */
    private @org.jetbrains.annotations.Nullable CompoundTag jarMob;

    public @org.jetbrains.annotations.Nullable CompoundTag jarMob() {
        return jarMob;
    }

    /** Puts a mob in the jar (emptying any item shown), or takes it out with null. */
    public void setJarMob(@org.jetbrains.annotations.Nullable CompoundTag mob) {
        jarMob = mob == null ? null : mob.copy();

        if (mob != null) {
            jarItem = null;
            jarItemId = null;
        }

        setChanged();

        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void loadJarItem(CompoundTag tag) {
        jarMob = tag.contains("JarMob", net.minecraft.nbt.Tag.TAG_COMPOUND) ? tag.getCompound("JarMob") : null;
        jarItem = null;
        jarItemId = tag.contains("JarItem", net.minecraft.nbt.Tag.TAG_STRING) ? tag.getString("JarItem") : null;

        if (jarItemId != null) {
            var id = net.minecraft.resources.ResourceLocation.tryParse(jarItemId);

            if (id != null) {
                jarItem = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id)
                    .filter(item -> item != net.minecraft.world.item.Items.AIR)
                    .orElse(null);
            }
        }
    }

    private void saveStandArmor(CompoundTag tag, HolderLookup.Provider registries) {
        var list = new net.minecraft.nbt.ListTag();
        for (int i = 0; i < standArmor.length; i++) {
            if (!standArmor[i].isEmpty()) {
                var entry = new CompoundTag();
                entry.putString("Slot", STAND_SLOTS.get(i).getName());
                entry.put("Item", standArmor[i].save(registries));
                list.add(entry);
            }
        }
        for (var entry : unreadStandArmor) {
            list.add(entry.copy());
        }
        if (!list.isEmpty()) {
            tag.put("ArmorStand", list);
        }
    }

    private void loadStandArmor(CompoundTag tag, HolderLookup.Provider registries) {
        java.util.Arrays.fill(standArmor, ItemStack.EMPTY);
        unreadStandArmor.clear();

        // Absent on blocks saved before this existed: no armor.
        for (var raw : tag.getList("ArmorStand", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) raw;
            int i = STAND_SLOTS.indexOf(net.minecraft.world.entity.EquipmentSlot.byName(entry.getString("Slot")));
            if (i >= 0) {
                var parsed = ItemStack.parse(registries, entry.getCompound("Item"));
                if (parsed.isPresent()) {
                    standArmor[i] = parsed.get();
                } else {
                    unreadStandArmor.add(entry.copy());
                }
            }
        }
    }

    // ---- The old 2-wide aquarium's fish: same fish logic, max 2 fish, no joining

    /** The old aquarium holds at most 2 fish. */
    public static final int OLD_AQUARIUM_FISH = 2;

    /** The old aquarium is 2 blocks long, so its creatures must fit a tank of 2. */
    public static final int OLD_AQUARIUM_LENGTH = 2;

    private final java.util.List<ItemStack> tankFish = new java.util.ArrayList<>();

    /** Saved fish whose item no longer exists, kept and written back unchanged (as {@link #unreadStandArmor}). */
    private final net.minecraft.nbt.ListTag unreadTankFish = new net.minecraft.nbt.ListTag();

    /** The old aquarium's fish, as their buckets (or full nets). Empty on every other design. */
    public java.util.List<ItemStack> tankFish() {
        return java.util.Collections.unmodifiableList(tankFish);
    }

    public void addTankFish(ItemStack stack) {
        tankFish.add(stack);
        syncToClients();
    }

    public ItemStack removeLastTankFish() {
        if (tankFish.isEmpty()) {
            return ItemStack.EMPTY;
        }
        var out = tankFish.remove(tankFish.size() - 1);
        syncToClients();
        return out;
    }

    private void syncToClients() {
        setChanged();

        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    private void saveTankFish(CompoundTag tag, HolderLookup.Provider registries) {
        if (!tankFish.isEmpty() || !unreadTankFish.isEmpty()) {
            var list = new net.minecraft.nbt.ListTag();
            for (var fish : tankFish)
                list.add(fish.save(registries));
            for (var entry : unreadTankFish)
                list.add(entry.copy());
            tag.put("AquariumFish", list);
        }
    }

    private void loadTankFish(CompoundTag tag, HolderLookup.Provider registries) {
        tankFish.clear();
        unreadTankFish.clear();

        // Absent on blocks saved before this existed: no fish.
        for (var entry : tag.getList("AquariumFish", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var parsed = ItemStack.parse(registries, entry);
            if (parsed.isPresent()) {
                if (!parsed.get().isEmpty()) {
                    tankFish.add(parsed.get());
                }
            } else {
                unreadTankFish.add(entry.copy());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // The stove: four burners that cook like a campfire and pop the food out done
    // ------------------------------------------------------------------------------------------------------------

    public static final int STOVE_BURNERS = 4;

    /**
     * Each burner's middle in the drawn pose's pixels (x, z), measured from the gHob burner plates of stove.geo.json
     * with BLib's mirrored model X; the plates' tops are at 15 px.
     */
    public static final float[][] STOVE_BURNER_SPOTS = { { -3F, -2F }, { 3F, -2F }, { -3F, 3F }, { 3F, 3F } };

    public static final float STOVE_HOB_TOP = 15F;

    private final ItemStack[] stoveFood = { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY };

    private final int[] stoveTime = new int[STOVE_BURNERS];

    private final int[] stoveTotal = new int[STOVE_BURNERS];

    /** True while any burner has food on it - the tick's early-out. */
    private boolean stoveCooking;

    /**
     * Burner entries whose food is from a removed mod: kept as saved and written back, and the burner stays taken, so
     * the food is there again if the mod returns.
     */
    private final CompoundTag[] stoveUnread = new CompoundTag[STOVE_BURNERS];

    /** Puts one raw food on a free burner for {@code cookTicks}; false when all four are taken. */
    public boolean placeStoveFood(ItemStack food, int cookTicks) {
        for (int i = 0; i < STOVE_BURNERS; i++) {
            if (stoveFood[i].isEmpty() && stoveUnread[i] == null) {
                stoveFood[i] = food;
                stoveTime[i] = 0;
                stoveTotal[i] = Math.max(1, cookTicks);
                stoveCooking = true;
                syncToClients();
                return true;
            }
        }

        return false;
    }

    /** The food on one burner (EMPTY when it is free) - read by the renderer. */
    public ItemStack stoveFoodAt(int burner) {
        return burner >= 0 && burner < STOVE_BURNERS ? stoveFood[burner] : ItemStack.EMPTY;
    }

    /** True while anything is cooking - the client's smoke and sizzle read this. */
    public boolean isStoveCooking() {
        return stoveCooking;
    }

    /** What is on the burners, for dropping when the stove is broken. */
    public java.util.List<ItemStack> stoveFood() {
        var out = new java.util.ArrayList<ItemStack>();

        for (var food : stoveFood) {
            if (!food.isEmpty()) {
                out.add(food);
            }
        }

        return out;
    }

    /**
     * Server tick: returns at once with nothing on the burners. Each food cooks for its campfire recipe's time, then
     * pops out above the stove as its cooked result; a food whose recipe has since gone comes back out raw.
     */
    public void stoveTick() {
        if (!stoveCooking || !(level instanceof net.minecraft.server.level.ServerLevel server)) {
            return;
        }

        var any = false;

        for (int i = 0; i < STOVE_BURNERS; i++) {
            if (stoveFood[i].isEmpty()) {
                continue;
            }

            any = true;

            if (++stoveTime[i] < stoveTotal[i]) {
                continue;
            }

            var input = new net.minecraft.world.item.crafting.SingleRecipeInput(stoveFood[i]);
            var out = server.getRecipeManager()
                .getRecipeFor(net.minecraft.world.item.crafting.RecipeType.CAMPFIRE_COOKING, input, server)
                .map(recipe -> recipe.value().assemble(input, server.registryAccess()))
                .orElse(stoveFood[i]);

            stoveFood[i] = ItemStack.EMPTY;
            stoveTime[i] = 0;
            net.minecraft.world.Containers.dropItemStack(
                server,
                worldPosition.getX() + 0.5,
                worldPosition.getY() + 1.0,
                worldPosition.getZ() + 0.5,
                out
            );
            server.playSound(
                null,
                worldPosition,
                net.minecraft.sounds.SoundEvents.CAMPFIRE_CRACKLE,
                net.minecraft.sounds.SoundSource.BLOCKS,
                0.8F,
                1.3F
            );
            syncToClients();
        }

        stoveCooking = any;
    }

    private void saveStove(CompoundTag tag, HolderLookup.Provider registries) {
        var anyUnread = java.util.Arrays.stream(stoveUnread).anyMatch(java.util.Objects::nonNull);

        if (!stoveCooking && !anyUnread) {
            return;
        }

        var list = new net.minecraft.nbt.ListTag();

        for (int i = 0; i < STOVE_BURNERS; i++) {
            if (stoveFood[i].isEmpty() && stoveUnread[i] != null) {
                list.add(stoveUnread[i].copy());
            } else if (!stoveFood[i].isEmpty()) {
                var entry = new CompoundTag();
                entry.putInt("Burner", i);
                entry.putInt("Time", stoveTime[i]);
                entry.putInt("Total", stoveTotal[i]);
                entry.put("Food", stoveFood[i].save(registries));
                list.add(entry);
            }
        }

        tag.put("StoveFood", list);
    }

    private void loadStove(CompoundTag tag, HolderLookup.Provider registries) {
        java.util.Arrays.fill(stoveFood, ItemStack.EMPTY);
        java.util.Arrays.fill(stoveUnread, null);
        stoveCooking = false;

        // Absent on blocks saved before this existed, and on any stove with nothing cooking.
        for (var raw : tag.getList("StoveFood", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var entry = (CompoundTag) raw;
            var i = entry.getInt("Burner");

            if (i < 0 || i >= STOVE_BURNERS) {
                continue;
            }

            var food = ItemStack.parse(registries, entry.getCompound("Food")).orElse(ItemStack.EMPTY);

            if (!food.isEmpty()) {
                stoveFood[i] = food;
                stoveTime[i] = entry.getInt("Time");
                stoveTotal[i] = Math.max(1, entry.getInt("Total"));
                stoveCooking = true;
            } else if (!entry.getCompound("Food").isEmpty()) {
                // An item this game can't read (its mod is gone): kept, not erased.
                stoveUnread[i] = entry.copy();
            }
        }
    }

    /** Puts {@code stack} on a mount and tells every client. */
    public void setItem(int mount, ItemStack stack) {
        if (mount < 0 || mount >= items.size()) {
            return;
        }

        items.set(mount, stack);
        setChanged();

        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.saveAdditional(tag, registries);

        if (hasMounts()) {
            com.blib.api.common.inventory.v1.UnreadItems.saveAllItems(tag, items, true, registries, itemsUnread);
        }

        if (storage != null && lootTable != null) {
            // Not rolled yet: keep the table (and seed) instead of an empty inventory.
            tag.putString("LootTable", lootTable.location().toString());
            if (lootTableSeed != 0L) {
                tag.putLong("LootTableSeed", lootTableSeed);
            }
        }

        if (storage != null) {
            tag.put("Storage", com.blib.api.common.inventory.v1.UnreadItems.saveContainer(storage, registries, storageUnread));
        }

        saveTankFish(tag, registries);
        saveStandArmor(tag, registries);
        saveJarItem(tag);
        saveStove(tag, registries);

        if (holotable && !holoMap.isEmpty()) {
            tag.put("HoloMap", holoMap.save(registries));
            tag.putIntArray("HoloHeights", holoHeights);
            tag.putByteArray("HoloKinds", holoKinds);
        }
    }

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag storageUnread = new net.minecraft.nbt.ListTag();

    /** Saved entries for items whose mod is not installed: kept and written back, never shown or dropped. */
    private final net.minecraft.nbt.ListTag itemsUnread = new net.minecraft.nbt.ListTag();

    @Override
    protected void loadAdditional(@NotNull CompoundTag tag, HolderLookup.@NotNull Provider registries) {
        super.loadAdditional(tag, registries);

        if (hasMounts()) {
            for (int i = 0; i < items.size(); i++) {
                items.set(i, ItemStack.EMPTY);
            }

            com.blib.api.common.inventory.v1.UnreadItems.loadAllItems(tag, items, registries, itemsUnread);
        }

        loadTankFish(tag, registries);
        loadStandArmor(tag, registries);
        loadJarItem(tag);
        loadStove(tag, registries);

        if (storage != null && tag.contains("LootTable", net.minecraft.nbt.Tag.TAG_STRING)) {
            var location = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("LootTable"));
            lootTable = location == null
                ? null
                : net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, location);
            lootTableSeed = tag.getLong("LootTableSeed");
        }

        if (storage != null && tag.contains("Storage")) {
            storage.clearContent();
            com.blib.api.common.inventory.v1.UnreadItems.loadContainer(
                storage,
                tag.getList("Storage", net.minecraft.nbt.Tag.TAG_COMPOUND),
                registries,
                storageUnread
            );
        }

        if (holotable) {
            holoMap = tag.contains("HoloMap") ? ItemStack.parse(registries, tag.get("HoloMap")).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
            var heights = tag.getIntArray("HoloHeights");
            var kinds = tag.getByteArray("HoloKinds");
            java.util.Arrays.fill(holoHeights, UNKNOWN);
            java.util.Arrays.fill(holoKinds, (byte) 0);

            if (heights.length == holoHeights.length && kinds.length == holoKinds.length) {
                System.arraycopy(heights, 0, holoHeights, 0, heights.length);
                System.arraycopy(kinds, 0, holoKinds, 0, kinds.length);
            }

            holoVersion++;
        }
    }

    @Override
    public @NotNull CompoundTag getUpdateTag(HolderLookup.@NotNull Provider registries) {
        // Only what clients draw goes in the update tag; storage contents stay on the server, so a room of lockers does
        // not send every inventory with every chunk.
        var tag = new CompoundTag();

        if (hasMounts()) {
            ContainerHelper.saveAllItems(tag, items, true, registries);
        }

        saveTankFish(tag, registries);
        saveStandArmor(tag, registries);
        syncJarItem(tag);
        saveStove(tag, registries);

        if (holotable && !holoMap.isEmpty()) {
            tag.put("HoloMap", holoMap.save(registries));
            tag.putIntArray("HoloHeights", holoHeights);
            tag.putByteArray("HoloKinds", holoKinds);
        }

        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return syncs() ? ClientboundBlockEntityDataPacket.create(this) : null;
    }
}
