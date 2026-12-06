package com.human.common.registry.init;

import com.blib.api.common.registry.v1.BLibHolder;
import com.blib.api.common.registry.v1.BLibRegistry;
import com.human.Human;
import com.human.common.gameplay.manual.ManualItem;
import com.human.common.gameplay.manual.ManualVolume;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/** The Building Better Worlds manuals ([stated] Nov 11), one item per volume. */
public final class HumanManuals {

    private static final BLibRegistry<Item> ITEMS = Human.MOD.registries().create(BuiltInRegistries.ITEM);

    public static final BLibHolder<Item> BUILDING_BETTER_WORLDS_1 = book(ManualVolume.BUILDING_BETTER_WORLDS_1);

    public static final BLibHolder<Item> BUILDING_BETTER_WORLDS_2 = book(ManualVolume.BUILDING_BETTER_WORLDS_2);

    public static final BLibHolder<Item> BUILDING_BETTER_WORLDS_3 = book(ManualVolume.BUILDING_BETTER_WORLDS_3);

    /** [stated] Nov 20 - the two Furnishing Better Worlds furniture catalogues. */
    public static final BLibHolder<Item> FURNISHING_BETTER_WORLDS_1 = book(ManualVolume.FURNISHING_BETTER_WORLDS_1);

    public static final BLibHolder<Item> FURNISHING_BETTER_WORLDS_2 = book(ManualVolume.FURNISHING_BETTER_WORLDS_2);

    /** [stated] Nov 20 - Building Better Life, the genetics manual. */
    public static final BLibHolder<Item> BUILDING_BETTER_LIFE_1 = book(ManualVolume.BUILDING_BETTER_LIFE_1);

    /** [stated] Dec 3 - The Cold Shoulder: Cryogenics and You, the Cryotech's book. */
    public static final BLibHolder<Item> THE_COLD_SHOULDER = book(ManualVolume.THE_COLD_SHOULDER);

    private HumanManuals() {}

    private static BLibHolder<Item> book(ManualVolume volume) {
        return ITEMS.createHolder(volume.id, () -> new ManualItem(volume, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    }

    /** The item for a volume, or null when the volume has no item yet. */
    public static Item item(ManualVolume volume) {
        return switch (volume) {
            case BUILDING_BETTER_WORLDS_1 -> BUILDING_BETTER_WORLDS_1.get();
            case BUILDING_BETTER_WORLDS_2 -> BUILDING_BETTER_WORLDS_2.get();
            case BUILDING_BETTER_WORLDS_3 -> BUILDING_BETTER_WORLDS_3.get();
            case FURNISHING_BETTER_WORLDS_1 -> FURNISHING_BETTER_WORLDS_1.get();
            case FURNISHING_BETTER_WORLDS_2 -> FURNISHING_BETTER_WORLDS_2.get();
            case BUILDING_BETTER_LIFE_1 -> BUILDING_BETTER_LIFE_1.get();
            case THE_COLD_SHOULDER -> THE_COLD_SHOULDER.get();
        };
    }

    public static void initialize() {
        ITEMS.registerAll();
    }
}
