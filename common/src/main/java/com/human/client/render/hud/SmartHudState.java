package com.human.client.render.hud;

import com.human.common.gameplay.item.gun.targeting.SmartTargeting;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Client-side state for the smart HUD: when the tracker last powered on and how far through its boot sweep it is. Timed
 * in wall-clock milliseconds, not ticks, so the sweep stays smooth at high frame rates. State lives here so the
 * renderer stays a pure function of it.
 */
public final class SmartHudState {

    /** Matched to the length of the boot sound so the sweep resolves as the tone settles. */
    public static final long BOOT_DURATION_MILLIS = 520L;

    private static @Nullable Item lastItem;

    private static @Nullable ResourceLocation lastModuleId;

    private static long bootStartedAtMillis;

    private static boolean pendingBootSound;

    /**
     * Re-boots the optic when the held item or its smart module changes. Compares only those two: a firing gun rewrites
     * other components every tick, and a whole-stack comparison re-booted the optic twenty times a second. Add any
     * other value that should re-boot it here by name.
     */
    public static void tick(ItemStack heldStack) {
        var item = heldStack.isEmpty() ? null : heldStack.getItem();
        var moduleId = heldStack.isEmpty() ? null : heldStack.get(HumanDataComponents.SMART_MODULE.get());

        if (item == lastItem && Objects.equals(moduleId, lastModuleId)) {
            return;
        }

        lastItem = item;
        lastModuleId = moduleId;

        if (SmartTargeting.hasTracker(heldStack)) {
            bootStartedAtMillis = now();
            pendingBootSound = true;
        } else {
            bootStartedAtMillis = 0L;
            pendingBootSound = false;
        }
    }

    /** 0.0 through 1.0 across the power-on sweep, or 1.0 once settled or when the animation is turned off. */
    public static float bootProgress(boolean animationEnabled) {
        if (!animationEnabled || bootStartedAtMillis == 0L) {
            return 1.0F;
        }

        var elapsed = now() - bootStartedAtMillis;

        return elapsed >= BOOT_DURATION_MILLIS ? 1.0F : Mth.clamp((float) elapsed / BOOT_DURATION_MILLIS, 0.0F, 1.0F);
    }

    public static boolean isBooting(boolean animationEnabled) {
        return bootProgress(animationEnabled) < 1.0F;
    }

    /**
     * True exactly once per power-on. A flag, not a time window: the renderer runs every frame, so a window would fire
     * the sound several times.
     */
    public static boolean consumeBootSound() {
        if (!pendingBootSound) {
            return false;
        }

        pendingBootSound = false;
        return true;
    }

    /**
     * Per-frame smoothing toward values that change per tick. Frame-rate compensated (retention raised to the elapsed
     * time) so the chase rate is the same at any fps.
     */
    private static float @Nullable [] boxChase;

    private static float healthGhost = -1.0F;

    // One clock per chase: both run in the same frame, so a shared clock gave the second an elapsed time of 0 and the
    // health ghost never trailed down.
    private static long lastBoxChaseMillis;

    private static long lastHealthChaseMillis;

    /** Half-life in milliseconds: how long the chase takes to close half the remaining gap. Lower is snappier. */
    private static final float BOX_HALF_LIFE_MILLIS = 55.0F;

    private static final float HEALTH_HALF_LIFE_MILLIS = 220.0F;

    public static float[] chaseBox(float[] destination) {
        var now = System.currentTimeMillis();
        var elapsed = elapsedMillis(lastBoxChaseMillis, now);
        lastBoxChaseMillis = now;

        if (boxChase == null || boxChase.length != destination.length) {
            boxChase = destination.clone();
            return boxChase;
        }

        var retention = (float) Math.pow(0.5D, elapsed / BOX_HALF_LIFE_MILLIS);

        for (var index = 0; index < destination.length; index++) {
            boxChase[index] = destination[index] + (boxChase[index] - destination[index]) * retention;
        }

        return boxChase;
    }

    public static void clearBoxChase() {
        boxChase = null;
    }

    /** The ghost bar only trails downward; healing snaps it straight to the new value. */
    public static float chaseHealth(float fraction) {
        var now = System.currentTimeMillis();
        var elapsed = elapsedMillis(lastHealthChaseMillis, now);
        lastHealthChaseMillis = now;

        if (healthGhost < 0.0F || fraction > healthGhost) {
            healthGhost = fraction;
            return healthGhost;
        }

        var retention = (float) Math.pow(0.5D, elapsed / HEALTH_HALF_LIFE_MILLIS);
        healthGhost = fraction + (healthGhost - fraction) * retention;

        return healthGhost;
    }

    public static void clearHealthGhost() {
        healthGhost = -1.0F;
    }

    private static float elapsedMillis(long last, long now) {
        return last == 0L ? 16L : Math.max(0L, Math.min(200L, now - last));
    }

    public static void reset() {
        lastItem = null;
        lastModuleId = null;
        bootStartedAtMillis = 0L;
        pendingBootSound = false;
        boxChase = null;
        healthGhost = -1.0F;
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    private SmartHudState() {
        throw new UnsupportedOperationException();
    }
}
