package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import com.human.common.gameplay.block.property.HumanBlockProperties;
import com.human.common.gameplay.machine.ElectricMachineKind;
import com.human.common.gameplay.menu.machine.ElectricMachineMenu;
import com.human.common.gameplay.uranium.UraniumProcessorBlock;
import com.human.common.gameplay.uranium.UraniumProcessorBlockEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * The Uranium Processor ([stated] Nov 12) - a four-chamber lead centrifuge that heats and pressurises uranium dust into
 * ingots, running on the shared machine code as {@link ElectricMachineKind#URANIUM_PROCESSOR}. Three editions, as with
 * the distributor and the vaporizer: the standard one (crafted), and Weyland-Yutani and USCM (fabricator only) - one
 * machine, three skins, one block entity type.
 * <p>
 * ⚠ The block entity type is typed as {@link ElectricMachineBlockEntity} - the shared machine code (ticker, menu,
 * pipes, wiring tool) is written against it - and builds a {@link UraniumProcessorBlockEntity}, which is one.
 * </p>
 */
public final class HumanUraniumProcessor {

    /** The three skins; {@code id} is the block id and its texture's name. */
    public enum Edition {

        STANDARD("uranium_processor"),
        WY("wy_uranium_processor"),
        USCM("uscm_uranium_processor");

        public final String id;

        Edition(String id) {
            this.id = id;
        }
    }

    private static final BLibRegistry<Block> BLOCKS = Human.MOD.registries().create(BuiltInRegistries.BLOCK);

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    private static final BLibRegistry<BlockEntityType<?>> BLOCK_ENTITY_TYPES = Human.MOD.registries()
        .create(BuiltInRegistries.BLOCK_ENTITY_TYPE);

    private static final BLibRegistry<MenuType<?>> MENUS = Human.MOD.registries().create(BuiltInRegistries.MENU);

    public static final BLibHolder<Block> URANIUM_PROCESSOR = BLOCKS.createHolder(
        Edition.STANDARD.id,
        () -> new UraniumProcessorBlock(properties(), Edition.STANDARD)
    );

    public static final BLibHolder<Block> WY_URANIUM_PROCESSOR = BLOCKS.createHolder(
        Edition.WY.id,
        () -> new UraniumProcessorBlock(properties(), Edition.WY)
    );

    public static final BLibHolder<Block> USCM_URANIUM_PROCESSOR = BLOCKS.createHolder(
        Edition.USCM.id,
        () -> new UraniumProcessorBlock(properties(), Edition.USCM)
    );

    public static final BLibHolder<Item> URANIUM_PROCESSOR_ITEM = ITEMS.createHolder(
        Edition.STANDARD.id,
        () -> new BlockItem(URANIUM_PROCESSOR.get(), new Item.Properties())
    );

    public static final BLibHolder<Item> WY_URANIUM_PROCESSOR_ITEM = ITEMS.createHolder(
        Edition.WY.id,
        () -> new BlockItem(WY_URANIUM_PROCESSOR.get(), new Item.Properties())
    );

    public static final BLibHolder<Item> USCM_URANIUM_PROCESSOR_ITEM = ITEMS.createHolder(
        Edition.USCM.id,
        () -> new BlockItem(USCM_URANIUM_PROCESSOR.get(), new Item.Properties())
    );

    public static final BLibHolder<BlockEntityType<ElectricMachineBlockEntity>> URANIUM_PROCESSOR_BLOCK_ENTITY = BLOCK_ENTITY_TYPES
        .createHolder(
            Edition.STANDARD.id,
            // One block entity type for all three editions - only the skin differs.
            () -> BlockEntityType.Builder.<ElectricMachineBlockEntity>of(
                UraniumProcessorBlockEntity::new,
                URANIUM_PROCESSOR.get(),
                WY_URANIUM_PROCESSOR.get(),
                USCM_URANIUM_PROCESSOR.get()
            ).build(null)
        );

    public static final BLibHolder<MenuType<ElectricMachineMenu>> URANIUM_PROCESSOR_MENU = MENUS.createHolder(
        Edition.STANDARD.id,
        () -> new MenuType<>(
            (id, inventory) -> new ElectricMachineMenu(ElectricMachineKind.URANIUM_PROCESSOR, id, inventory),
            FeatureFlagSet.of()
        )
    );

    private HumanUraniumProcessor() {}

    /** Exactly the other tier-1 machines' properties (the distributor, freezer, press, grinder...). */
    private static BlockBehaviour.Properties properties() {
        return HumanBlockProperties.STEEL.build();
    }

    public static void initialize() {
        BLOCKS.registerAll();
        ITEMS.registerAll();
        BLOCK_ENTITY_TYPES.registerAll();
        MENUS.registerAll();
    }
}
