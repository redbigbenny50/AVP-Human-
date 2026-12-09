package com.human.common.gameplay.item.gun;

import com.human.common.gameplay.item.ItemCooldownUser;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Server-owned heat and lockout state for any gun with a {@link GunHeatProfile}. Heat lives on the stack (GUN_HEAT /
 * GUN_OVERHEATED components), not in a field, since items are shared singletons; it syncs because the client draws the
 * barrel tint. Applies to marines too, through the same {@code GunShootContext} pipeline.
 */
public final class GunHeat {

    /**
     * The warning pulses by being re-sent then cleared on alternate phases of this period; the vanilla action bar has
     * no blink of its own, only a slow fade.
     */
    private static final int WARNING_FLASH_PERIOD_IN_TICKS = 20;

    /**
     * Current heat, worked out from the stored heat and the game time it was set (GUN_HEAT_TICK). The stack changes
     * only when a shot adds heat: rewriting it every tick to cool made the server resend the slot and re-test
     * advancement criteria, causing stutter. Cools by {@link GunHeatProfile#passiveCoolingPerTick()}, or
     * {@link GunHeatProfile#overheatedCoolingPerTick()} while overheated until zero; also cools in a chest.
     */
    public static int getHeat(ItemStack stack, Level level) {
        var stored = stack.getOrDefault(HumanDataComponents.GUN_HEAT.get(), 0);

        if (stored <= 0) {
            return 0;
        }

        var profile = profileOf(stack);

        if (profile == null) {
            return stored;
        }

        var elapsed = elapsedTicks(stack, level);
        var rate = stack.getOrDefault(HumanDataComponents.GUN_OVERHEATED.get(), false)
            ? profile.overheatedCoolingPerTick()
            : profile.passiveCoolingPerTick();
        var cooled = (double) elapsed * rate;

        return cooled >= stored ? 0 : (int) (stored - cooled);
    }

    /** {@return whether the gun is locked out} Overheated until its heat has cooled all the way to zero. */
    public static boolean isOverheated(ItemStack stack, Level level) {
        return stack.getOrDefault(HumanDataComponents.GUN_OVERHEATED.get(), false) && getHeat(stack, level) > 0;
    }

    public static float getHeatFraction(ItemStack stack, GunHeatProfile profile, Level level) {
        return getHeat(stack, level) / (float) profile.maxHeat();
    }

    /**
     * Ticks since the heat was set. No timestamp (an old stack) or one later than now (from another world) counts as
     * long cooled, so a gun can never be stuck hot.
     */
    private static long elapsedTicks(ItemStack stack, Level level) {
        var setAt = stack.get(HumanDataComponents.GUN_HEAT_TICK.get());
        var now = level.getGameTime();

        if (setAt == null || setAt > now) {
            return Long.MAX_VALUE / 4;
        }

        return now - setAt;
    }

    private static @org.jetbrains.annotations.Nullable GunHeatProfile profileOf(ItemStack stack) {
        return stack.getItem() instanceof com.human.common.gameplay.item.GunItem gun
            ? gun.getGunConfig().heatProfile()
            : null;
    }

    public static void addShotHeat(LivingEntity shooter, ItemStack stack, Item gunItem, GunHeatProfile profile) {
        var level = shooter.level();
        var heat = Math.min(profile.maxHeat(), getHeat(stack, level) + profile.heatPerShot());
        stack.set(HumanDataComponents.GUN_HEAT.get(), heat);
        stack.set(HumanDataComponents.GUN_HEAT_TICK.get(), level.getGameTime());

        // A shot only gets here when the gun is not overheated, so any flag still on the stack is stale: clear it.
        stack.remove(HumanDataComponents.GUN_OVERHEATED.get());

        if (heat < profile.maxHeat()) {
            return;
        }

        stack.set(HumanDataComponents.GUN_OVERHEATED.get(), true);
        // The quench: vanilla's lava-meets-water hiss. Played server-side to everyone nearby (null excluded player),
        // shooter
        // and marines included, and only on the shot that crosses the ceiling, so once per overheat.
        level.playSound(
            null,
            shooter.getX(),
            shooter.getY(),
            shooter.getZ(),
            SoundEvents.LAVA_EXTINGUISH,
            SoundSource.PLAYERS,
            1.0F,
            // Slightly low and slightly random so a squad of overheating gunners does not sound like one gun.
            0.8F + shooter.getRandom().nextFloat() * 0.2F
        );

        var cooldowns = ItemCooldownUser.getItemCooldownsOrNull(shooter);

        if (cooldowns != null) {
            cooldowns.addCooldown(gunItem, profile.lockoutTicks());
        }

        var overheatedMessage = profile.overheatedMessage();

        if (shooter instanceof Player player && overheatedMessage != null) {
            player.displayClientMessage(Component.literal(overheatedMessage), true);
        }
    }

    public static void tickWarning(Entity holder, ItemStack stack, GunHeatProfile profile) {
        if (profile.warningThreshold() <= 0.0F || !(holder instanceof Player player)) {
            return;
        }

        var heat = getHeat(stack, holder.level());

        if (heat <= 0) {
            return;
        }

        var overheated = isOverheated(stack, holder.level());

        if (!overheated && heat < profile.maxHeat() * profile.warningThreshold()) {
            return;
        }

        var phase = holder.tickCount % WARNING_FLASH_PERIOD_IN_TICKS;

        if (phase == 0) {
            var message = overheated ? profile.overheatedMessage() : profile.overheatingMessage();

            if (message != null) {
                player.displayClientMessage(Component.literal(message), true);
            }
        } else if (phase == WARNING_FLASH_PERIOD_IN_TICKS / 2) {
            // The dark half of the blink. Clearing beats waiting for the fade.
            player.displayClientMessage(Component.empty(), true);
        }
    }

    /**
     * Smoke that thins as the barrels cool: density follows the heat fraction, so it cannot outlive the cooldown. Sent
     * with {@code ServerLevel.sendParticles} so everyone tracking sees it. Only while held (called from inventoryTick
     * with {@code selected}).
     */
    public static void tickSmoke(Entity holder, ItemStack stack, GunHeatProfile profile) {
        if (!(holder.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        var heatFraction = getHeatFraction(stack, profile, holder.level());

        if (heatFraction <= profile.smokeThreshold()) {
            return;
        }

        // Rescaled so the visible band spans 0..1 rather than starting a third of the way up.
        var intensity = (heatFraction - profile.smokeThreshold()) / (1.0F - profile.smokeThreshold());

        // Interval, not count: fewer bursts less often reads as thinning; a lower count just flickers. Every other tick
        // at
        // full heat, about once a second when nearly cool.
        var interval = Math.max(2, Math.round(2.0F + (1.0F - intensity) * 18.0F));

        if (holder.tickCount % interval != 0) {
            return;
        }

        // Roughly where the barrels sit: eye height, a little forward.
        var forward = holder.getLookAngle().scale(0.6D);
        var x = holder.getX() + forward.x;
        var y = holder.getEyeY() - 0.15D;
        var z = holder.getZ() + forward.z;

        // Always plain SMOKE, not LARGE_SMOKE: vanilla smoke has no size control, so the smaller type is the only way
        // to keep
        // puffs small. An overheated gun emits two puffs per interval instead.
        var count = isOverheated(stack, holder.level()) ? 2 : 1;

        serverLevel.sendParticles(ParticleTypes.SMOKE, x, y, z, count, 0.02D, 0.01D, 0.02D, 0.005D);
    }

    private GunHeat() {}
}
