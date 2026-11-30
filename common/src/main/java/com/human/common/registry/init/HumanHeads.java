package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.head.HumanHeadBlock;
import com.human.common.gameplay.head.HumanHeadBlockEntity;
import com.human.common.gameplay.head.HumanHeadItem;
import com.human.common.gameplay.head.HumanWallHeadBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.PushReaction;

/**
 * Nov 29 - the human head: [stated] "any human from the modules drops its head with its skin". One floor block, one
 * wall block, one item (its look is a component, so every human's face is the same item), one block entity.
 */
public final class HumanHeads {

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = Human.MOD.registries()
        .create(BuiltInRegistries.BLOCK_ENTITY_TYPE);

    public static final BLibHolder<HumanHeadBlock> HUMAN_HEAD = BLOCKS.createHolder(
        "human_head",
        () -> new HumanHeadBlock(properties())
    );

    public static final BLibHolder<HumanWallHeadBlock> HUMAN_WALL_HEAD = BLOCKS.createHolder(
        "human_wall_head",
        () -> new HumanWallHeadBlock(properties().dropsLike(HUMAN_HEAD.get()))
    );

    public static final BLibHolder<HumanHeadItem> HUMAN_HEAD_ITEM = ITEMS.createHolder(
        "human_head",
        () -> new HumanHeadItem(HUMAN_HEAD.get(), HUMAN_WALL_HEAD.get(), new Item.Properties().rarity(Rarity.UNCOMMON))
    );

    public static final BLibHolder<BlockEntityType<HumanHeadBlockEntity>> BLOCK_ENTITY = BLOCK_ENTITY_TYPES.createHolder(
        "human_head",
        () -> BlockEntityType.Builder.of(HumanHeadBlockEntity::new, HUMAN_HEAD.get(), HUMAN_WALL_HEAD.get()).build(null)
    );

    private HumanHeads() {}

    /** Vanilla's head block properties. */
    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of()
            .instrument(NoteBlockInstrument.CUSTOM_HEAD)
            .strength(1.0F)
            .pushReaction(PushReaction.DESTROY);
    }

    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
        BLOCK_ENTITY_TYPES.registerAll();
    }
}
