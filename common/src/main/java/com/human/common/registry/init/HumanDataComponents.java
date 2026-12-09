package com.human.common.registry.init;

import com.blib.api.common.codec.v1.stream.adapter.J2MStreamCodecAdapter;
import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.component.ArmorCaseContainerContents;
import com.human.common.gameplay.component.GeneReaderContents;
import com.human.common.gameplay.component.GeneReaderMode;
import com.human.common.gameplay.component.SyringeContents;
import com.human.common.gameplay.component.SyringeMode;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.function.UnaryOperator;

public class HumanDataComponents {

    private static final BLibRegistry<DataComponentType<?>> REGISTRY = Human.MOD.registries().create(BuiltInRegistries.DATA_COMPONENT_TYPE);

    /** The fuse panel a wiring tool has selected (dimension and position), for binding devices. */
    public static final BLibHolder<DataComponentType<net.minecraft.core.GlobalPos>> SELECTED_FUSE_PANEL = create(
        "selected_fuse_panel",
        builder -> builder.persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC)
    );

    /**
     * The device a wiring tool has selected (device first, then the panel): dimension and position of a block device.
     * Synced so the tooltip can show it.
     */
    public static final BLibHolder<DataComponentType<net.minecraft.core.GlobalPos>> SELECTED_FUSE_DEVICE = create(
        "selected_fuse_device",
        builder -> builder.persistent(net.minecraft.core.GlobalPos.CODEC).networkSynchronized(net.minecraft.core.GlobalPos.STREAM_CODEC)
    );

    /** The sentry turret a wiring tool has selected (device first, then the panel), by UUID. */
    public static final BLibHolder<DataComponentType<java.util.UUID>> SELECTED_FUSE_SENTRY = create(
        "selected_fuse_sentry",
        builder -> builder.persistent(net.minecraft.core.UUIDUtil.CODEC).networkSynchronized(net.minecraft.core.UUIDUtil.STREAM_CODEC)
    );

    /** A Skin Kit's skin: the id of a skin defined in a resource pack. */
    public static final BLibHolder<DataComponentType<net.minecraft.resources.ResourceLocation>> SENTRY_SKIN = create(
        "sentry_skin",
        builder -> builder.persistent(net.minecraft.resources.ResourceLocation.CODEC)
            .networkSynchronized(net.minecraft.resources.ResourceLocation.STREAM_CODEC)
    );

    /** A human head's look (skin, eyes, hair, beard and their colours). Synced: the client draws it. */
    public static final BLibHolder<DataComponentType<com.human.common.gameplay.head.HumanHeadLook>> HUMAN_HEAD_LOOK = create(
        "human_head_look",
        builder -> builder.persistent(com.human.common.gameplay.head.HumanHeadLook.CODEC)
            .networkSynchronized(com.human.common.gameplay.head.HumanHeadLook.STREAM_CODEC)
            .cacheEncoding()
    );

    /**
     * Stored charge on an item: a broken power block (written by
     * {@code PowerNodeBlockEntity.collectImplicitComponents}, restored on placement), battery items, charged tools and
     * the sentry turret. Synced so tooltips can show it.
     */
    public static final BLibHolder<DataComponentType<Long>> STORED_POWER = create(
        "stored_power",
        builder -> builder.persistent(Codec.LONG)
            .networkSynchronized(ByteBufCodecs.VAR_LONG)
            .cacheEncoding()
    );

    /**
     * The closed breaker faces, carried on a broken power block's item so a wired room need not be reconfigured. Names,
     * not a bitmask, so a change in direction order cannot change their meaning; unknown names are skipped.
     */
    public static final BLibHolder<DataComponentType<java.util.List<String>>> POWER_PORTS = create(
        "power_ports",
        builder -> builder.persistent(Codec.STRING.listOf())
            .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()))
            .cacheEncoding()
    );

    /**
     * A broken machine's settings (on/off, priority, redstone mode, port faces, output switches, filter, a
     * distributor's chamber), carried beside its items ({@code minecraft:container}) and fluid
     * ({@link #FLUID_CONTENT}). Written only when something differs from a new machine, so an untouched one still
     * stacks with a crafted one.
     */
    public static final BLibHolder<DataComponentType<net.minecraft.world.item.component.CustomData>> MACHINE_SETTINGS = create(
        "machine_settings",
        builder -> builder.persistent(net.minecraft.world.item.component.CustomData.CODEC)
            .networkSynchronized(net.minecraft.world.item.component.CustomData.STREAM_CODEC)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Integer>> AMMUNITION = create(
        "ammunition",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<ArmorCaseContainerContents>> ARMOR_CASE_CONTAINER = create(
        "armor_case_container",
        builder -> builder.persistent(ArmorCaseContainerContents.CODEC)
            .networkSynchronized(new J2MStreamCodecAdapter<>(ArmorCaseContainerContents.STREAM_CODEC))
            .cacheEncoding()
    );

    /**
     * The fluid in a universal canister - any registered fluid, from any mod, by the millibucket. See
     * {@link com.human.common.gameplay.item.canister.UniversalCanisterItem}.
     */
    public static final BLibHolder<DataComponentType<com.human.common.gameplay.fluid.FluidContent>> FLUID_CONTENT = create(
        "fluid_content",
        builder -> builder.persistent(com.human.common.gameplay.fluid.FluidContent.HOLDING_CODEC)
            .networkSynchronized(com.human.common.gameplay.fluid.FluidContent.STREAM_CODEC)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Integer>> CANISTER_CAPACITY = create(
        "canister_capacity",
        builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    /**
     * The id of a targeting profile fitted by a bolt-on smart module. Synced because the client draws the smart HUD. An
     * id rather than the whole profile, so balance changes reach existing modules.
     */
    public static final BLibHolder<DataComponentType<ResourceLocation>> SMART_MODULE = create(
        "smart_module",
        builder -> builder.persistent(ResourceLocation.CODEC)
            .networkSynchronized(ResourceLocation.STREAM_CODEC)
            .cacheEncoding()
    );

    /**
     * Heat of any gun with a heat profile. Persistent so a gun put away hot comes back hot, synced because the client
     * tints the barrel from it. The old {@code old_painless_heat} / {@code old_painless_overheated} types below stay
     * registered only so saved stacks carrying them still load.
     */
    public static final BLibHolder<DataComponentType<Integer>> GUN_HEAT = create(
        "gun_heat",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    /**
     * The game time GUN_HEAT was last written. Heat is worked out from the two on read (GunHeat), so it need not be
     * rewritten every tick while a gun cools.
     */
    public static final BLibHolder<DataComponentType<Long>> GUN_HEAT_TICK = create(
        "gun_heat_tick",
        builder -> builder.persistent(Codec.LONG)
            .networkSynchronized(ByteBufCodecs.VAR_LONG)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Boolean>> GUN_OVERHEATED = create(
        "gun_overheated",
        builder -> builder.persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .cacheEncoding()
    );

    /** The chem thrower's loaded vapor, by {@code VaporKind} id. Absent until the gun is first loaded. */
    public static final BLibHolder<DataComponentType<String>> CHEM_VAPOR = create(
        "chem_vapor",
        builder -> builder.persistent(Codec.STRING)
            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            .cacheEncoding()
    );

    /**
     * The vapor the chem thrower showed before its last reload ("" for an empty gun): the renderer keeps that tank's
     * skin on through the remove and purge, then switches for the insert.
     */
    public static final BLibHolder<DataComponentType<String>> CHEM_PREVIOUS_VAPOR = create(
        "chem_previous_vapor",
        builder -> builder.persistent(Codec.STRING)
            .networkSynchronized(ByteBufCodecs.STRING_UTF8)
            .cacheEncoding()
    );

    /** Game time the chem thrower's last reload began - the tank skin swaps on the clips' timing from here. */
    public static final BLibHolder<DataComponentType<Long>> CHEM_RELOAD_TICK = create(
        "chem_reload_tick",
        builder -> builder.persistent(Codec.LONG)
            .networkSynchronized(ByteBufCodecs.VAR_LONG)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Integer>> GUN_ANIMATION_ID = create(
        "gun_animation_id",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Integer>> GUN_ANIMATION_TYPE = create(
        "gun_animation_type",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    /**
     * The tick the gun last fired, used to spin the barrels down on a timeout: the server never learns that fire was
     * released, only that C2SGunFirePayload stopped arriving.
     */
    public static final BLibHolder<DataComponentType<Integer>> OLD_PAINLESS_LAST_FIRE_TICK = create(
        "old_painless_last_fire_tick",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    /** Ticks elapsed since the wind-down started, so the animation type can be cleared once it has played out. */
    public static final BLibHolder<DataComponentType<Integer>> OLD_PAINLESS_SPIN_DOWN_TICK = create(
        "old_painless_spin_down_tick",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    /**
     * Old Painless's barrel spin phase: 0 stopped, 1 spinning up, 2 looping. On the stack, since item instances are
     * shared; synced because the client animator reads it.
     */
    public static final BLibHolder<DataComponentType<Integer>> OLD_PAINLESS_SPIN_PHASE = create(
        "old_painless_spin_phase",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<GeneReaderContents>> GENE_READER_CONTENTS = create(
        "gene_reader_contents",
        builder -> builder.persistent(GeneReaderContents.CODEC)
            .networkSynchronized(new J2MStreamCodecAdapter<>(GeneReaderContents.STREAM_CODEC))
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<GeneReaderMode>> GENE_READER_MODE = create(
        "gene_reader_mode",
        builder -> builder.persistent(GeneReaderMode.CODEC)
            .networkSynchronized(new J2MStreamCodecAdapter<>(GeneReaderMode.STREAM_CODEC))
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Boolean>> IS_FIRING = create(
        "is_firing",
        builder -> builder.persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Boolean>> MARINE_OWNED = create(
        "marine_owned",
        builder -> builder.persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .cacheEncoding()
    );

    /**
     * Synced because only the server sets it but the client renders the flash; unsynced, the flash only arrived when
     * another component happened to change.
     */
    public static final BLibHolder<DataComponentType<Integer>> MUZZLE_FLASH_DURATION_IN_TICKS = create(
        "muzzle_flash_duration_in_ticks",
        builder -> builder.persistent(Codec.INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<SyringeContents>> SYRINGE_CONTENTS = create(
        "syringe_contents",
        builder -> builder.persistent(SyringeContents.CODEC)
            .networkSynchronized(new J2MStreamCodecAdapter<>(SyringeContents.STREAM_CODEC))
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<SyringeMode>> SYRINGE_MODE = create(
        "syringe_mode",
        builder -> builder.persistent(SyringeMode.CODEC)
            .networkSynchronized(new J2MStreamCodecAdapter<>(SyringeMode.STREAM_CODEC))
            .cacheEncoding()
    );

    // Old Painless overheat (superseded by GUN_HEAT; kept registered for saved stacks).
    public static final BLibHolder<DataComponentType<Integer>> OLD_PAINLESS_HEAT = create(
        "old_painless_heat",
        builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT)
            .networkSynchronized(ByteBufCodecs.VAR_INT)
            .cacheEncoding()
    );

    public static final BLibHolder<DataComponentType<Boolean>> OLD_PAINLESS_OVERHEATED = create(
        "old_painless_overheated",
        builder -> builder.persistent(Codec.BOOL)
            .networkSynchronized(ByteBufCodecs.BOOL)
            .cacheEncoding()
    );

    /**
     * The Cryo Station's Frost Coating on a melee weapon: hits left, and whether it turned the shimmer on. Synced: the
     * tooltip counts it down. See {@link com.human.common.gameplay.cryotech.FrostCoating}.
     */
    public static final BLibHolder<DataComponentType<com.human.common.gameplay.cryotech.FrostCoating.Coat>> FROST_COATING = create(
        "frost_coating",
        builder -> builder.persistent(com.human.common.gameplay.cryotech.FrostCoating.Coat.CODEC)
            .networkSynchronized(com.human.common.gameplay.cryotech.FrostCoating.Coat.STREAM_CODEC)
    );

    private static <T> BLibHolder<DataComponentType<T>> create(
        String id,
        UnaryOperator<DataComponentType.Builder<T>> unaryOperator
    ) {
        return REGISTRY.createHolder(id, () -> unaryOperator.apply(DataComponentType.builder()).build());
    }

    public static void initialize() {
        REGISTRY.registerAll();
    }
}
