package com.human.common.gameplay.aquarium;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Nov 2 - what can live in an aquarium. One place decides it, so the tank, its screen, the re-form and the old 2-wide
 * aquarium all agree.
 * <ul>
 * <li>Any {@link MobBucketItem}: vanilla's cod, salmon, pufferfish, tropical fish (every pattern), axolotl, tadpole,
 * and any other mod's mob buckets.</li>
 * <li>Ben's Sharks' own bucket items - plain items, not MobBucketItems - matched by registry name, so there is no
 * dependency on that mod. [stated] Nov 2: its megalodon and whale shark have no bucket and stay out.</li>
 * <li>A full Specimen Net, carrying the creature it caught.</li>
 * <li>[stated] Nov 2: a sea creature's spawn egg - fish, squid, dolphins, axolotls, turtles, tadpoles, and any other
 * mod's water creatures. Land mobs' eggs are refused.</li>
 * </ul>
 */
public final class AquariumCreatures {

    /** [stated] Nov 2: creatures are drawn "about 35% smaller" in a tank. */
    public static final float TANK_SCALE = 0.65F;

    /** Ben's Sharks bucket item -> the creature inside (its fish_bucket items have no single creature and stay out). */
    private static final Map<String, String> BENS_SHARKS_BUCKETS = Map.of(
        "benssharks:barracuda_bucket",
        "benssharks:barracuda",
        "benssharks:blacktip_reef_shark_bucket",
        "benssharks:blacktip_reef_shark",
        "benssharks:bonnethead_shark_bucket",
        "benssharks:bonnethead_shark",
        "benssharks:cookiecutter_shark_bucket",
        "benssharks:cookiecutter_shark",
        "benssharks:krill_bucket",
        "benssharks:krill",
        "benssharks:pilot_fish_bucket",
        "benssharks:pilot_fish",
        "benssharks:remora_bucket",
        "benssharks:remora"
    );

    private AquariumCreatures() {}

    /** True for anything holding a creature a tank can take (whether it is small enough is {@link #fits}). */
    public static boolean isFishBucket(ItemStack stack) {
        return !stack.isEmpty() && typeOf(stack) != null;
    }

    /** The creature an item holds, or null. */
    public static @Nullable EntityType<?> typeOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }

        if (stack.getItem() instanceof MobBucketItem bucket) {
            return ((com.human.mixin.MobBucketItemAccessor) bucket).avp_human$getType();
        }

        if (stack.getItem() instanceof SpecimenNetItem) {
            return SpecimenNetItem.creature(stack);
        }

        if (stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem egg) {
            var type = egg.getType(stack);
            return isSeaCreature(type) ? type : null;
        }

        var bens = BENS_SHARKS_BUCKETS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());

        if (bens != null) {
            return BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(bens)).orElse(null);
        }

        return null;
    }

    /**
     * A creature that lives in water: vanilla's water categories (fish, squid, dolphins, axolotls - and every other
     * mod's water creatures, which use the same categories), plus turtles and tadpoles, which vanilla files under
     * CREATURE.
     */
    public static boolean isSeaCreature(EntityType<?> type) {
        var category = type.getCategory();
        return category == net.minecraft.world.entity.MobCategory.WATER_CREATURE
            || category == net.minecraft.world.entity.MobCategory.WATER_AMBIENT
            || category == net.minecraft.world.entity.MobCategory.UNDERGROUND_WATER_CREATURE
            || category == net.minecraft.world.entity.MobCategory.AXOLOTLS
            || type == EntityType.TURTLE
            || type == EntityType.TADPOLE;
    }

    /**
     * Uses up what the player put in: a spawn egg is spent one at a time (and not at all in creative); a bucket or net
     * becomes its empty self.
     */
    public static void spend(net.minecraft.world.entity.player.Player player, net.minecraft.world.InteractionHand hand, ItemStack stack) {
        if (stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem) {
            stack.consume(1, player);
        } else if (!player.getAbilities().instabuild) {
            player.setItemInHand(hand, emptied(stack));
        }
    }

    /** True when a tank whose longest side is {@code longestSide} has room for this creature's size. */
    public static boolean fits(ItemStack stack, int longestSide) {
        var type = typeOf(stack);
        return type != null && AquariumSizes.fits(type, longestSide);
    }

    /** The tank length this item's creature needs. */
    public static int requiredLength(ItemStack stack) {
        var type = typeOf(stack);
        return type == null ? Integer.MAX_VALUE : AquariumSizes.requiredLength(type);
    }

    /** What the player keeps after putting the creature in: an empty net for a net, an empty bucket otherwise. */
    public static ItemStack emptied(ItemStack stack) {
        if (stack.getItem() instanceof SpecimenNetItem) {
            return new ItemStack(com.human.common.registry.init.HumanAquarium.SPECIMEN_NET.get());
        }

        return new ItemStack(Items.BUCKET);
    }

    /** True when taking this creature out needs an empty bucket to carry it (a full net carries itself). */
    public static boolean needsBucket(ItemStack stack) {
        return !(stack.getItem() instanceof SpecimenNetItem) && !(stack.getItem() instanceof net.minecraft.world.item.SpawnEggItem);
    }

    /**
     * A display copy of the creature for drawing in a tank - never added to the world. It carries the item's own data:
     * a bucket's through vanilla's {@code Bucketable.loadFromBucketTag} (tropical fish pattern, axolotl colour...), a
     * net's as the creature's full saved state.
     */
    public static @Nullable Entity createDisplay(Level level, ItemStack stack) {
        var type = typeOf(stack);

        if (type == null) {
            return null;
        }

        var entity = type.create(level);

        if (entity == null) {
            return null;
        }

        if (stack.getItem() instanceof SpecimenNetItem) {
            var saved = SpecimenNetItem.creatureData(stack);

            if (saved != null) {
                try {
                    entity.load(saved);
                } catch (RuntimeException ignored) {
                    // a creature whose saved data no longer loads is still drawn, in its default look
                }
            }
        } else {
            var data = stack.get(DataComponents.BUCKET_ENTITY_DATA);

            if (data != null && entity instanceof net.minecraft.world.entity.animal.Bucketable bucketable) {
                bucketable.loadFromBucketTag(data.copyTag());
            }
        }

        ((com.human.mixin.EntityWaterAccessor) entity).avp_human$setWasTouchingWater(true);
        return entity;
    }
}
