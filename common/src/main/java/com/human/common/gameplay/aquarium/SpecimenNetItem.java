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
 * Nov 2 - the Specimen Net: scoops up a sea creature so it can go into an aquarium. [stated] Nov 2: always part of
 * avp_human, it catches dolphins and turtles, and every Hybrid Aquatic creature small enough for a tank when that mod
 * is installed (whale sharks and giant squid are not). Which creatures it takes is the specimen_net_catchable tag.
 * <p>
 * [stated] Nov 28: "let the specimen net capture other ocean mobs from the other mods we have on the server". So the
 * tag is no longer the only way in - see {@link #isCatchable}: any mod's water creature is caught without being listed,
 * the tag adds the ones that do not look like water creatures to the game (guardians, Abyssia's sea floor animals), and
 * {@code avp_human:specimen_net_uncatchable} takes any creature back out.
 * </p>
 * <p>
 * An empty net used on a creature it can catch does so: its whole saved state goes into the net, which becomes the full
 * net. A full net used on a block lets it go there as itself (with a fresh UUID, so it can never clash with anything),
 * and the net is empty again. A full net put into a tank gives the empty net back.
 * </p>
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

    /** The saved state of the creature in a full net, or null. */
    public static @Nullable CompoundTag creatureData(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? null : data.copyTag().getCompound(CREATURE_DATA);
    }

    /**
     * Whether the net takes this creature (its size is a separate question - see {@link AquariumSizes}).
     * <ul>
     * <li>Never: anything in the uncatchable tag, bosses, and players.</li>
     * <li>Always: anything in the catchable tag.</li>
     * <li>Otherwise any mod's water creature: one filed under the game's water categories (fish, squid, dolphins,
     * axolotls), a {@code WaterAnimal}, or a mob that can only move through water.</li>
     * </ul>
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
        if (full || !target.isAlive() || !isCatchable(target)) {
            return InteractionResult.PASS;
        }

        // Too long for even the largest tank (20 blocks): left where it is, and the player is told why.
        if (!AquariumSizes.fits(target.getType(), AquariumSizes.LONGEST_TANK)) {
            if (!player.level().isClientSide) {
                player.displayClientMessage(Component.translatable("message.avp_human.aquarium.too_big"), true);
            }

            return InteractionResult.sidedSuccess(player.level().isClientSide);
        }

        if (player.level() instanceof ServerLevel level) {
            var saved = new CompoundTag();
            target.saveWithoutId(saved);
            var data = new CompoundTag();
            data.putString(CREATURE, BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
            data.put(CREATURE_DATA, saved);

            var caught = new ItemStack(com.human.common.registry.init.HumanAquarium.SPECIMEN_NET_FULL.get());
            caught.set(DataComponents.CUSTOM_DATA, CustomData.of(data));

            if (target.hasCustomName()) {
                caught.set(DataComponents.CUSTOM_NAME, target.getCustomName());
            }

            // Dec 6 - [stated] "Specimen net is bugged; when you capture a mob with it, the net with captured mob just
            // disappear". The game looks at the stack it handed us once we return: if that stack is EMPTY (and the
            // player is not in creative) it empties the hand (Player.interactOn). The old code shrank the net to
            // nothing and put the full net in the hand - which the game then wiped, taking the creature with it. In
            // creative the game hands over a copy and skips that step, which is why it only showed in survival.
            // So the last net in the hand is never shrunk: the full net simply takes its place.
            if (player.getAbilities().instabuild) {
                // creative keeps the empty net (the game does not use items up); the full one is added beside it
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
            // Dec 6 - a full net said what it held and not how to let it go ([stated] "How do you release animals from
            // the specimen net? Is it possible").
            tooltip.add(Component.translatable("tooltip.avp_human.specimen_net.release").withStyle(ChatFormatting.DARK_GRAY));
        } else if (!full) {
            tooltip.add(Component.translatable("tooltip.avp_human.specimen_net.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
