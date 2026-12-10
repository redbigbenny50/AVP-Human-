package com.human.common.gameplay.aquarium;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * The Specimen Net: scoops up a creature so it can go into an aquarium or a specimen jar. See {@link #isCatchable} for
 * which creatures it takes.
 * <p>
 * An empty net used on a catchable creature stores its whole saved state and becomes the full net. A full net used on a
 * block releases it there (with a fresh UUID); a full net put into a tank gives the empty net back.
 */
public class SpecimenNetItem extends Item {

    public static final TagKey<EntityType<?>> CATCHABLE = TagKey.create(
        Registries.ENTITY_TYPE,
        com.human.HumanResources.location("specimen_net_catchable")
    );

    /** Creatures the net must never take, whatever the rules below say. Empty by default; a datapack fills it. */
    public static final TagKey<EntityType<?>> UNCATCHABLE = TagKey.create(
        Registries.ENTITY_TYPE,
        com.human.HumanResources.location("specimen_net_uncatchable")
    );

    /** The shared boss tag (c:bosses): a boss is never scooped into a net. */
    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("c", "bosses")
    );

    private static final String CREATURE = "avp_human_creature";

    private static final String CREATURE_DATA = "avp_human_creature_data";

    /** "jar" for a small land mob caught for a specimen jar; absent for a sea creature (and older nets). */
    private static final String CREATURE_KIND = "avp_human_creature_kind";

    private static final String KIND_JAR = "jar";

    private final boolean full;

    public SpecimenNetItem(boolean full, Properties properties) {
        super(properties);
        this.full = full;
    }

    public boolean isFull() {
        return full;
    }

    /** The creature in a full net, or null. */
    public static @Nullable EntityType<?> creature(ItemStack stack) {
        if (!(stack.getItem() instanceof SpecimenNetItem net) || !net.full) {
            return null;
        }

        var data = stack.get(DataComponents.CUSTOM_DATA);

        if (data == null) {
            return null;
        }

        var id = data.copyTag().getString(CREATURE);
        var key = ResourceLocation.tryParse(id);
        return key == null ? null : BuiltInRegistries.ENTITY_TYPE.getOptional(key).orElse(null);
    }

    /**
     * True when a full net holds a sea creature (for a tank), false when it holds a small land mob for a specimen jar,
     * which a tank must never take.
     */
    public static boolean holdsSeaCreature(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || !KIND_JAR.equals(data.copyTag().getString(CREATURE_KIND));
    }

    /** The creature in a full net, as a specimen jar keeps it (type under "id"), or null. */
    public static @Nullable CompoundTag jarCreature(ItemStack stack) {
        var type = creature(stack);
        var saved = creatureData(stack);

        if (type == null || saved == null) {
            return null;
        }

        var copy = saved.copy();
        copy.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
        return copy;
    }

    /** A full net holding a jar's mob (type under "id"), for taking it out of a specimen jar. */
    public static ItemStack withJarCreature(CompoundTag mob) {
        var saved = mob.copy();
        var id = saved.getString("id");
        saved.remove("id");
        var data = new CompoundTag();
        data.putString(CREATURE, id);
        data.put(CREATURE_DATA, saved);
        data.putString(CREATURE_KIND, KIND_JAR);
        var caught = new ItemStack(com.human.common.registry.init.HumanAquarium.SPECIMEN_NET_FULL.get());
        caught.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return caught;
    }

    /** A creature that lives in water, by the net's own rules. A specimen jar never takes these. */
    public static boolean livesInWater(LivingEntity target) {
        var type = target.getType();

        return type.is(CATCHABLE)
            || AquariumCreatures.isSeaCreature(type)
            || target instanceof net.minecraft.world.entity.animal.WaterAnimal
            || target instanceof net.minecraft.world.entity.Mob mob
                && mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
    }

    /** The saved state of the creature in a full net, or null. */
    public static @Nullable CompoundTag creatureData(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag().getCompound(CREATURE_DATA);
    }

    /**
     * Whether the net takes this creature (size is a separate question - see {@link AquariumSizes}). Never: the
     * uncatchable tag, bosses and players. Always: the catchable tag. Otherwise any water creature: the game's water
     * spawn categories, a {@code WaterAnimal}, or a mob that can only move through water.
     */
    public static boolean isCatchable(LivingEntity target) {
        var type = target.getType();

        if (target instanceof Player || type.is(UNCATCHABLE) || type.is(BOSSES)) {
            return false;
        }

        if (type.is(CATCHABLE) || AquariumCreatures.isSeaCreature(type)) {
            return true;
        }

        return target instanceof net.minecraft.world.entity.animal.WaterAnimal
            || target instanceof net.minecraft.world.entity.Mob mob
                && mob.getNavigation() instanceof net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
    }

    @Override
    public @NotNull InteractionResult interactLivingEntity(
        @NotNull ItemStack stack,
        @NotNull Player player,
        @NotNull LivingEntity target,
        @NotNull InteractionHand hand
    ) {
        // The net also catches the small land mobs a specimen jar takes.
        var sea = isCatchable(target);
        var forJar = !sea && com.human.common.gameplay.cosmetic.JarSpecimens.fits(target, player);

        if (full || !target.isAlive() || !sea && !forJar) {
            return InteractionResult.PASS;
        }

        // Too long for even the largest tank: left where it is, and the player is told why.
        if (sea && !AquariumSizes.fits(target.getType(), AquariumSizes.LONGEST_TANK)) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(Component.translatable("message.avp_human.aquarium.too_big"), true);
            }

            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }

        if (player.level() instanceof ServerLevel level) {
            // Riders and leads stay behind, as for the specimen jar: the save would otherwise carry the riders, which
            // dismount into the world when it is discarded and come out a second time when it is released.
            target.ejectPassengers();
            target.stopRiding();

            if (target instanceof net.minecraft.world.entity.Leashable leashed && leashed.isLeashed()) {
                leashed.dropLeash(true, true);
            }

            var saved = new CompoundTag();
            target.saveWithoutId(saved);
            var data = new CompoundTag();
            data.putString(CREATURE, BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
            data.put(CREATURE_DATA, saved);

            if (forJar) {
                data.putString(CREATURE_KIND, KIND_JAR);
            }

            var caught = new ItemStack(com.human.common.registry.init.HumanAquarium.SPECIMEN_NET_FULL.get());
            caught.set(DataComponents.CUSTOM_DATA, CustomData.of(data));

            if (target.hasCustomName()) {
                caught.set(DataComponents.CUSTOM_NAME, target.getCustomName());
            }

            // Never shrink the last net in the hand: if the returned stack is empty the game clears the hand
            // (Player.interactOn) and would wipe the full net with the creature in it. The full net takes its place
            // instead.
            if (player.getAbilities().instabuild) {
                // Creative keeps the empty net (items are not used up); the full one is added beside it
                if (!player.getInventory().add(caught)) {
                    player.drop(caught, false);
                }
            } else if (stack.getCount() <= 1) {
                player.setItemInHand(hand, caught);
            } else {
                stack.shrink(1);

                if (!player.getInventory().add(caught)) {
                    player.drop(caught, false);
                }
            }

            level.playSound(null, target.blockPosition(), SoundEvents.BUCKET_FILL_FISH, SoundSource.PLAYERS, 1.0F, 1.0F);
            target.discard();
        }

        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public @NotNull InteractionResult useOn(@NotNull UseOnContext context) {
        if (!full) {
            return InteractionResult.PASS;
        }

        var stack = context.getItemInHand();
        var type = creature(stack);

        if (type == null) {
            return InteractionResult.PASS;
        }

        if (context.getLevel() instanceof ServerLevel level) {
            var pos = context.getClickedPos().relative(context.getClickedFace());
            var entity = type.create(level, null, pos, MobSpawnType.BUCKET, true, false);

            if (entity == null) {
                return InteractionResult.FAIL;
            }

            var saved = creatureData(stack);

            if (saved != null && !saved.isEmpty()) {
                entity.load(saved);
            }

            entity.setUUID(UUID.randomUUID());
            entity.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, context.getRotation(), 0.0F);
            level.addFreshEntity(entity);
            level.playSound(null, pos, SoundEvents.BUCKET_EMPTY_FISH, SoundSource.PLAYERS, 1.0F, 1.0F);

            var player = context.getPlayer();

            if (player == null || !player.getAbilities().instabuild) {
                var empty = new ItemStack(com.human.common.registry.init.HumanAquarium.SPECIMEN_NET.get());

                if (player != null) {
                    player.setItemInHand(context.getHand(), empty);
                }
            }
        }

        return InteractionResult.sidedSuccess(context.getLevel().isClientSide);
    }

    @Override
    public void appendHoverText(
        @NotNull ItemStack stack,
        @NotNull TooltipContext context,
        @NotNull List<Component> tooltip,
        @NotNull TooltipFlag flag
    ) {
        var type = creature(stack);

        if (type != null) {
            tooltip.add(
                Component.translatable("tooltip.avp_human.specimen_net.holds", type.getDescription()).withStyle(ChatFormatting.GRAY)
            );
            // A full net also says how to release what it holds.
            tooltip.add(
                Component.translatable(
                    holdsSeaCreature(stack) ? "tooltip.avp_human.specimen_net.release" : "tooltip.avp_human.specimen_net.release_jar"
                ).withStyle(ChatFormatting.DARK_GRAY)
            );
        } else if (!full) {
            tooltip.add(Component.translatable("tooltip.avp_human.specimen_net.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
