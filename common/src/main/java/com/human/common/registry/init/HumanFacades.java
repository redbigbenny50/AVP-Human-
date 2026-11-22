package com.human.common.registry.init;

import com.blib.api.common.block.v1.BlockPropertyBuilder;
import com.blib.api.common.block.v1.facade.FacadeBlock;
import com.blib.api.common.block.v1.facade.FacadeBlockEntity;
import com.blib.api.common.block.v1.facade.FacadeShape;
import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * ⭐ PLASTIC FACADES - frame blocks in the 14 BLib facade shapes. [stated] Nov 3: one smooth plastic frame in the
 * quarry-frame style, see-through until disguised (hiding pipes and cables is phase 3).
 * <p>
 * Shapes, placement, collision and the generated model all come from BLib ({@link FacadeBlock}); BLib swaps the model
 * in for every facade at bake, so each block here only needs a blockstate pointing at {@code block/plastic_facade}.
 * Disguising ([stated] Nov 3: right-click with a solid full block, sneak + right-click with empty hands to take it
 * back) is BLib's too; the one {@link FacadeBlockEntity} type below covers all 14 shapes (Nov 5: plus the vertical slab
 * and its two corners).
 * </p>
 * <p>
 * [stated] Nov 3 recipes, stonecutter only: any of the 88 full plastic blocks ({@link #FACADE_SOURCES}) gives 4 Plastic
 * Facades; a Plastic Facade gives 2 of each half-height shape or 1 of each full-height shape.
 * </p>
 * Acid-proof like all plastic: the facades join the {@code avp_human:plastic} block tag, which avp_alien's
 * {@code acid_immune} and {@code xenomorph_immune} tags already include (see {@code HumanBlockTagProvider}).
 */
public final class HumanFacades {

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = Human.MOD.registries()
        .create(BuiltInRegistries.BLOCK_ENTITY_TYPE);

    /** The 88 full plastic blocks a Plastic Facade is cut from. Filled by {@code HumanItemTagProvider}. */
    public static final TagKey<Item> FACADE_SOURCES = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, "plastic_facade_sources")
    );

    private static final Map<FacadeShape, BLibHolder<Block>> SHAPE_TO_BLOCK = new EnumMap<>(FacadeShape.class);

    private static final Map<FacadeShape, BLibHolder<Item>> SHAPE_TO_ITEM = new EnumMap<>(FacadeShape.class);

    public static final BLibHolder<Block> PLASTIC_FACADE = create(FacadeShape.BLOCK);

    public static final BLibHolder<Block> PLASTIC_FACADE_SLAB = create(FacadeShape.SLAB);

    public static final BLibHolder<Block> PLASTIC_FACADE_STAIRS = create(FacadeShape.STAIRS);

    public static final BLibHolder<Block> PLASTIC_FACADE_SLOPE = create(FacadeShape.SLOPE);

    public static final BLibHolder<Block> PLASTIC_FACADE_HALF_SLOPE = create(FacadeShape.HALF_SLOPE);

    public static final BLibHolder<Block> PLASTIC_FACADE_OUTSIDE_CORNER = create(FacadeShape.OUTSIDE_CORNER);

    public static final BLibHolder<Block> PLASTIC_FACADE_HALF_OUTSIDE_CORNER = create(FacadeShape.HALF_OUTSIDE_CORNER);

    public static final BLibHolder<Block> PLASTIC_FACADE_INSIDE_CORNER = create(FacadeShape.INSIDE_CORNER);

    public static final BLibHolder<Block> PLASTIC_FACADE_HALF_INSIDE_CORNER = create(FacadeShape.HALF_INSIDE_CORNER);

    public static final BLibHolder<Block> PLASTIC_FACADE_TRIANGLE = create(FacadeShape.TRIANGLE);

    public static final BLibHolder<Block> PLASTIC_FACADE_SLAB_TRIANGLE = create(FacadeShape.SLAB_TRIANGLE);

    // Nov 5 - [stated] vertical half slabs and their corners.
    public static final BLibHolder<Block> PLASTIC_FACADE_VERTICAL_SLAB = create(FacadeShape.VERTICAL_SLAB);

    public static final BLibHolder<Block> PLASTIC_FACADE_VERTICAL_OUTSIDE_CORNER = create(FacadeShape.VERTICAL_OUTSIDE_CORNER);

    public static final BLibHolder<Block> PLASTIC_FACADE_VERTICAL_INSIDE_CORNER = create(FacadeShape.VERTICAL_INSIDE_CORNER);

    /** What a disguised facade is disguised as. Only disguised facades have one. */
    public static final BLibHolder<BlockEntityType<FacadeBlockEntity>> PLASTIC_FACADE_BLOCK_ENTITY = BLOCK_ENTITY_TYPES
        .createHolder(
            "plastic_facade",
            () -> BlockEntityType.Builder.<FacadeBlockEntity>of(
                (pos, state) -> new FacadeBlockEntity(HumanFacades.PLASTIC_FACADE_BLOCK_ENTITY.get(), pos, state),
                SHAPE_TO_BLOCK.values().stream().map(BLibHolder::get).toArray(Block[]::new)
            ).build(null)
        );

    private HumanFacades() {}

    /** Registry path for a shape: {@code plastic_facade} for the block, {@code plastic_facade_<shape>} otherwise. */
    public static String path(FacadeShape shape) {
        return shape == FacadeShape.BLOCK ? "plastic_facade" : "plastic_facade_" + shape.getSerializedName();
    }

    /** Every facade block, in shape order. */
    public static Map<FacadeShape, BLibHolder<Block>> blocks() {
        return Collections.unmodifiableMap(SHAPE_TO_BLOCK);
    }

    /** Every facade item, in shape order. */
    public static Map<FacadeShape, BLibHolder<Item>> items() {
        return Collections.unmodifiableMap(SHAPE_TO_ITEM);
    }

    public static List<BLibHolder<Block>> blockList() {
        return List.copyOf(SHAPE_TO_BLOCK.values());
    }

    private static BLibHolder<Block> create(FacadeShape shape) {
        var path = path(shape);
        BLibHolder<Block> block = BLOCKS.createHolder(
            path,
            () -> new FacadeBlock(shape, () -> PLASTIC_FACADE_BLOCK_ENTITY.get(), properties().build())
        );
        SHAPE_TO_BLOCK.put(shape, block);
        SHAPE_TO_ITEM.put(shape, ITEMS.createHolder(path, () -> new BlockItem(block.get(), new Item.Properties())));
        return block;
    }

    /**
     * Plastic's own values (HumanBlockProperties.PLASTIC: stone sound, strength 4, needs the right tool), built FRESH:
     * the shared PLASTIC builder is mutable (it has copy()), so chaining onto it could change every plastic block. ⚠ NO
     * noOcclusion(): FacadeBlock's occlusion shape switches with the disguise (see-through frame, solid when
     * disguised), and noOcclusion would switch that off for good. Never blocks vision, suffocates or conducts redstone.
     */
    private static BlockPropertyBuilder properties() {
        return BlockPropertyBuilder.of()
            .requiresCorrectToolForDrops()
            .sound(SoundType.STONE)
            .strength(4, 4)
            .isViewBlocking((state, level, pos) -> false)
            .isSuffocating((state, level, pos) -> false)
            .isRedstoneConductor((state, level, pos) -> false);
    }

    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
        BLOCK_ENTITY_TYPES.registerAll();
    }
}
