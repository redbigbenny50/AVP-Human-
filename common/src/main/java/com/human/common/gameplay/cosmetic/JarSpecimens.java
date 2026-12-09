package com.human.common.gameplay.cosmetic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Small mobs kept alive in a specimen jar, playing only their idle animations. Caught by right-clicking the mob with a
 * jar, or via the Specimen Net; released with sneak + click on a held jar or into an empty net from a placed jar.
 * <p>
 * Fits: anything in {@link #MOBS}, or a land mob at most {@link #MAX_WIDTH} wide and {@link #MAX_HEIGHT} tall. Never:
 * players, bosses, {@link #BLOCKED}, someone else's pet, a baby of a bigger animal, or a mob that needs water.
 */
public final class JarSpecimens {

    /** Mobs that always fit, whatever their size: they are shrunk to fit the glass. */
    public static final TagKey<EntityType<?>> MOBS = TagKey.create(
        Registries.ENTITY_TYPE,
        com.human.HumanResources.location("specimen_jar_mobs")
    );

    /** Mobs that never go in a jar, whatever the rules say. Empty by default; a datapack fills it. */
    public static final TagKey<EntityType<?>> BLOCKED = TagKey.create(
        Registries.ENTITY_TYPE,
        com.human.HumanResources.location("specimen_jar_blocked")
    );

    private static final TagKey<EntityType<?>> BOSSES = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("c", "bosses")
    );

    /** The size rule, in blocks: a silverfish, an endermite, a rabbit fit; a chicken, a cat, a parrot do not. */
    public static final float MAX_WIDTH = 0.5F;

    public static final float MAX_HEIGHT = 0.6F;

    /** Where a jar item keeps its mob. */
    private static final String ITEM_KEY = "avp_human_jar_mob";

    private JarSpecimens() {}

    /** Whether this mob may go into a jar (the player may be null when nobody is doing it). */
    public static boolean fits(LivingEntity target, @Nullable Player player) {
        var type = target.getType();

        if (target instanceof Player || !target.isAlive() || type.is(BLOCKED) || type.is(BOSSES)) {
            return false;
        }

        // Someone else's pet stays theirs.
        if (
            target instanceof OwnableEntity pet
                && pet.getOwnerUUID() != null
                && (player == null || !pet.getOwnerUUID().equals(player.getUUID()))
        ) {
            return false;
        }

        if (type.is(MOBS)) {
            return true;
        }

        if (target.isBaby() || com.human.common.gameplay.aquarium.SpecimenNetItem.livesInWater(target)) {
            return false;
        }

        return target.getBbWidth() <= MAX_WIDTH && target.getBbHeight() <= MAX_HEIGHT;
    }

    /** Whether a saved mob (from a net) may go into a jar. Its type must be known; a missing mod's mob is refused. */
    public static boolean fits(Player player, ServerLevel level, CompoundTag saved) {
        // A broken or missing-mod save is refused, never a crash (it stays in the net).
        try {
            var made = EntityType.create(saved.copy(), level).orElse(null);
            return made instanceof LivingEntity living && fits(living, player);
        } catch (RuntimeException | LinkageError broken) {
            return false;
        }
    }

    /** Takes the mob out of the world: its whole saved state, its type under "id". */
    public static CompoundTag capture(LivingEntity target) {
        target.ejectPassengers();
        target.stopRiding();

        if (target instanceof net.minecraft.world.entity.Leashable leashed && leashed.isLeashed()) {
            leashed.dropLeash(true, true);
        }

        var saved = new CompoundTag();
        target.saveWithoutId(saved);
        saved.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString());
        target.discard();
        return saved;
    }

    /**
     * Lets a saved mob go at a spot, facing {@code yaw}. A fresh id, so it can never clash with anything (a jar copied
     * in creative). False when its mod is missing - the caller keeps it.
     */
    public static boolean release(ServerLevel level, CompoundTag saved, BlockPos pos, float yaw) {
        try {
            var mob = EntityType.loadEntityRecursive(saved.copy(), level, entity -> entity);

            if (mob == null) {
                return false;
            }

            mob.setUUID(UUID.randomUUID());
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0.0F);
            return level.addFreshEntity(mob);
        } catch (RuntimeException | LinkageError broken) {
            // A save its mod can no longer read: it stays in the jar, untouched.
            return false;
        }
    }

    /** The mob's name to show: its own name if it has one, otherwise its kind; a missing mod's mob shows its id. */
    public static Component name(CompoundTag saved) {
        if (saved.contains("CustomName", net.minecraft.nbt.Tag.TAG_STRING)) {
            try {
                var custom = Component.Serializer.fromJson(saved.getString("CustomName"), net.minecraft.core.RegistryAccess.EMPTY);

                if (custom != null) {
                    return custom;
                }
            } catch (RuntimeException ignored) {
                // Falls back to its kind.
            }
        }

        var type = EntityType.by(saved);
        return type.isPresent() ? type.get().getDescription() : Component.literal(saved.getString("id"));
    }

    /** The mob a jar item carries, or null. */
    public static @Nullable CompoundTag fromItem(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);

        if (data == null) {
            return null;
        }

        var tag = data.copyTag();
        return tag.contains(ITEM_KEY, net.minecraft.nbt.Tag.TAG_COMPOUND) ? tag.getCompound(ITEM_KEY) : null;
    }

    /** Puts a mob in a jar item, or takes it out with null. */
    public static void toItem(ItemStack stack, @Nullable CompoundTag mob) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();

        if (mob == null) {
            data.remove(ITEM_KEY);
        } else {
            data.put(ITEM_KEY, mob.copy());
        }

        if (data.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
    }
}
