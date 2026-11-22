package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.aquarium.AquariumTankBlock;
import com.human.common.gameplay.aquarium.AquariumTankBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/** Nov 2 - the lab aquarium: its tank block, item and block entity. */
public final class HumanAquarium {

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = Human.MOD.registries()
        .create(BuiltInRegistries.BLOCK_ENTITY_TYPE);

    private static final BLibRegistry<net.minecraft.world.inventory.MenuType<?>> MENUS = Human.MOD.registries()
        .create(BuiltInRegistries.MENU);

    public static final BLibHolder<Block> AQUARIUM_TANK = BLOCKS.createHolder(
        "aquarium_tank",
        () -> new AquariumTankBlock(
            BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(3.0F, 6.0F)
                .requiresCorrectToolForDrops()
                .sound(SoundType.METAL)
                .noOcclusion()
                .isViewBlocking((state, level, pos) -> false)
                .isSuffocating((state, level, pos) -> false)
                .isRedstoneConductor((state, level, pos) -> false)
                .lightLevel(AquariumTankBlock::lightOf)
        )
    );

    public static final BLibHolder<Item> AQUARIUM_TANK_ITEM = ITEMS.createHolder(
        "aquarium_tank",
        () -> new BlockItem(AQUARIUM_TANK.get(), new Item.Properties())
    );

    public static final BLibHolder<BlockEntityType<AquariumTankBlockEntity>> AQUARIUM_TANK_BLOCK_ENTITY = BLOCK_ENTITY_TYPES.createHolder(
        "aquarium_tank",
        () -> BlockEntityType.Builder.of(AquariumTankBlockEntity::new, AQUARIUM_TANK.get()).build(null)
    );

    /** The tank's two-table screen (decorations, fish). */
    public static final BLibHolder<net.minecraft.world.inventory.MenuType<com.human.common.gameplay.aquarium.AquariumMenu>> AQUARIUM_MENU =
        MENUS.createHolder(
            "aquarium",
            () -> new net.minecraft.world.inventory.MenuType<>(
                com.human.common.gameplay.aquarium.AquariumMenu::new,
                net.minecraft.world.flag.FeatureFlagSet.of()
            )
        );

    /**
     * [stated] Nov 2: the Specimen Net is part of avp_human - it catches dolphins, turtles and Hybrid Aquatic's
     * creatures.
     */
    public static final BLibHolder<Item> SPECIMEN_NET = ITEMS.createHolder(
        "specimen_net",
        () -> new com.human.common.gameplay.aquarium.SpecimenNetItem(false, new Item.Properties().stacksTo(1))
    );

    /** A Specimen Net holding a creature. */
    public static final BLibHolder<Item> SPECIMEN_NET_FULL = ITEMS.createHolder(
        "specimen_net_full",
        () -> new com.human.common.gameplay.aquarium.SpecimenNetItem(true, new Item.Properties().stacksTo(1))
    );

    private HumanAquarium() {}

    /** Loads the class so its holders register (called from {@link Human}). */
    /**
     * Registers everything above. BLib's createHolder only records an entry; nothing exists in the game until its
     * registry's registerAll() runs here, during mod initialization (blocks first, so the item and block entity can use
     * the block). Same order as HumanQuarry.
     */
    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
        BLOCK_ENTITY_TYPES.registerAll();
        MENUS.registerAll();
    }
}
