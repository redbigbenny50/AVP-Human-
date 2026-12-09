package com.human.client.render.cryo;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The client-only copies the cryotank renderer draws its frozen specimens with. Being in this set is what gives an
 * entity the frost overlay and the frozen pose; nothing else ever lands in it, so a live mob is never affected.
 * <p>
 * Weak: a copy is dropped with the tank renderer's cache, and this set lets it go too.
 * </p>
 */
public final class CryoDisplay {

    private static final Set<Entity> DISPLAYS = Collections.newSetFromMap(new WeakHashMap<>());

    /**
     * Where a copy's centre bone sits in its frozen pose, in model space (blocks, before the body's turn and the mob's
     * own scale). Written by {@link CryoPose} each frame the copy is posed, read by the tank renderer to put that point
     * in the middle of the tank. Absent for a specimen whose pose names no centre bone.
     */
    private static final Map<Entity, Vector3f> CENTRES = new WeakHashMap<>();

    private CryoDisplay() {}

    public static void mark(Entity entity) {
        DISPLAYS.add(entity);
    }

    /**
     * Empties the hands of the copy drawn in the tank and takes off a banner worn on the head, so a pillager's crossbow
     * doesn't poke through the glass. Only this display copy changes; the specimen thaws out with everything it had.
     */
    public static void disarm(Entity entity) {
        if (!(entity instanceof net.minecraft.world.entity.LivingEntity living)) {
            return;
        }

        living.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
        living.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, net.minecraft.world.item.ItemStack.EMPTY);

        if (
            living.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD)
                .getItem() instanceof net.minecraft.world.item.BannerItem
        ) {
            living.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.item.ItemStack.EMPTY);
        }
    }

    public static boolean isDisplay(Entity entity) {
        return !DISPLAYS.isEmpty() && DISPLAYS.contains(entity);
    }

    /**
     * The copy's frozen pose as drawn: the posed model's box {minX, minY, minZ, maxX, maxY, maxZ} in model space (blocks,
     * before the body's turn and the mob's scale), measured by {@link CryoPose}. The tank fits the specimen by this, not
     * its hitbox, since a curled queen is taller than her hitbox.
     */
    private static final Map<Entity, float[]> BOUNDS = new WeakHashMap<>();

    public static void setBounds(Entity entity, float @Nullable [] bounds) {
        if (bounds == null) {
            BOUNDS.remove(entity);
        } else {
            BOUNDS.put(entity, bounds);
        }
    }

    public static float @Nullable [] bounds(Entity entity) {
        return BOUNDS.isEmpty() ? null : BOUNDS.get(entity);
    }

    public static void setCentre(Entity entity, @Nullable Vector3f centre) {
        if (centre == null) {
            CENTRES.remove(entity);
        } else {
            CENTRES.put(entity, centre);
        }
    }

    public static @Nullable Vector3f centre(Entity entity) {
        return CENTRES.isEmpty() ? null : CENTRES.get(entity);
    }
}
