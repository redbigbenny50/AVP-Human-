package com.human.common.gameplay.item.gun.chem;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.blib.api.common.server.v1.ServerScheduler;
import com.human.Human;
import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.gun.GunData;
import com.human.common.gameplay.item.gun.animation.GunAnimationEvents;
import com.human.common.gameplay.vapor.VaporKind;
import com.human.common.network.packet.S2COpenChemWheelPayload;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;

/**
 * The chem thrower's reload. With a tank on: remove, then purge (the leftover vapor jets out, {@code purgeJet}),
 * leaving the gun empty. Then one carried kind loads straight away, or two or more open the wheel
 * ({@code ChemWheelScreen}); then insert. Nothing is removed unless a tank can follow; the same vapor may only be
 * swapped below 10%. The server re-checks every step. Switching away mid-reload leaves the gun empty. A tank is used up
 * whole; creative loads free.
 */
public final class ChemThrowerReloading {

    /** Clip lengths: reload.remove 1.458 s, reload.purge 0.417 s (played 3 times), reload.insert 1.625 s. */
    public static final int REMOVE_TICKS = 29;

    public static final int PURGE_TICKS = 25;

    public static final int INSERT_TICKS = 33;

    /** Taking the tank off and purging it - after which the gun is empty. */
    public static final int UNLOAD_TICKS = REMOVE_TICKS + PURGE_TICKS;

    /** The whole reload with no pause at the wheel: what GunData reports as the reload time. */
    public static final int RELOAD_TICKS = UNLOAD_TICKS + INSERT_TICKS;

    /** Quick Charge: each level takes this much off the remove and insert (the other guns' 20% a level). */
    private static final double QUICK_CHARGE_PER_LEVEL = 0.2;

    /**
     * Quick Charge speeds the remove and insert, never the purge: 1.0, 0.8, 0.6, 0.4 of the normal time for none / I /
     * II / III. The clips ({@code ChemThrowerAnimator}) and every timing here follow the same numbers.
     */
    public static double quickChargeScale(net.minecraft.world.level.Level level, ItemStack gun) {
        var quickCharge = com.blib.api.common.enchantment.v1.EnchantmentUtil.getLevel(
            level,
            gun,
            net.minecraft.world.item.enchantment.Enchantments.QUICK_CHARGE
        );

        return Math.max(0.25, 1.0 - QUICK_CHARGE_PER_LEVEL * Math.max(0, quickCharge));
    }

    public static int removeTicks(net.minecraft.world.level.Level level, ItemStack gun) {
        return Math.max(1, (int) Math.round(REMOVE_TICKS * quickChargeScale(level, gun)));
    }

    public static int insertTicks(net.minecraft.world.level.Level level, ItemStack gun) {
        return Math.max(1, (int) Math.round(INSERT_TICKS * quickChargeScale(level, gun)));
    }

    /** The flamethrower's rule: a tank may be swapped for the same vapor once below this fraction. */
    private static final float RELOAD_THRESHOLD = 0.10F;

    // The trigger on an empty gun with no tanks reaches reload every tick (auto-reload), so "No vapor tank" is
    // sent at most once a second per player.
    /**
     * The reload in progress, per player, tied to the one gun that started it, so switching to another chem thrower
     * never loads the wrong gun.
     */
    private record ActiveReload(
        ItemStack gun,
        long endTick
    ) {}

    private static final java.util.Map<Player, ActiveReload> ACTIVE = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static final java.util.Map<Player, Long> NO_TANK_SHOWN = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static final long NO_TANK_INTERVAL_TICKS = 20L;

    private ChemThrowerReloading() {}

    private static void noTank(Player player) {
        var now = player.level().getGameTime();
        var last = NO_TANK_SHOWN.get(player);

        if (last == null || now - last >= NO_TANK_INTERVAL_TICKS || now < last) {
            NO_TANK_SHOWN.put(player, now);
            player.displayClientMessage(Component.translatable("message.avp_human.chem_thrower.no_tank"), true);
        }
    }

    public static boolean isChemThrower(Item item) {
        return item instanceof GunItem gunItem && gunItem.getGunConfig() == GunData.CHEM_THROWER;
    }

    public static boolean isChemThrower(ItemStack stack) {
        return isChemThrower(stack.getItem());
    }

    /** The vapor the gun sprays. A gun with rounds but no vapor recorded (made by a command) reads as CRYO. */
    public static VaporKind loaded(ItemStack gun) {
        var kind = recorded(gun);
        return kind == null ? VaporKind.CRYO : kind;
    }

    /** The vapor recorded on the gun, or null if it has never been loaded. */
    public static @Nullable VaporKind recorded(ItemStack gun) {
        return VaporKind.byId(gun.get(HumanDataComponents.CHEM_VAPOR.get()));
    }

    /** The tank on the gun right now: none when it is empty. */
    public static @Nullable VaporKind onGun(ItemStack gun) {
        return gun.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0) > 0 ? loaded(gun) : null;
    }

    /**
     * Which tank the gun shows at this game time: none when out of ammo, except the tank being taken off while the
     * remove clip plays.
     */
    public static @Nullable VaporKind visibleTank(ItemStack gun, net.minecraft.world.level.Level level) {
        var gameTime = level.getGameTime();

        if (gun.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0) > 0) {
            return loaded(gun);
        }

        var previous = VaporKind.byId(gun.get(HumanDataComponents.CHEM_PREVIOUS_VAPOR.get()));
        var started = gun.get(HumanDataComponents.CHEM_RELOAD_TICK.get());

        if (previous != null && started != null) {
            var since = gameTime - started;

            if (since >= 0 && since < removeTicks(level, gun)) {
                return previous;
            }
        }

        return null;
    }

    /** The kinds of filled vapor tank the player carries. */
    public static Set<VaporKind> carriedKinds(Player player) {
        var kinds = EnumSet.noneOf(VaporKind.class);
        var inventory = player.getInventory();

        for (var stack : inventory.items) {
            add(kinds, stack);
        }

        for (var stack : inventory.offhand) {
            add(kinds, stack);
        }

        return kinds;
    }

    private static void add(Set<VaporKind> kinds, ItemStack stack) {
        var kind = VaporKind.fromTank(stack);

        if (kind != null) {
            kinds.add(kind);
        }
    }

    /** Whether a reload has to ask: two or more kinds carried. */
    public static boolean needsChoice(Player player) {
        return choiceKinds(player).size() >= 2;
    }

    /**
     * The kinds the reload wheel offers: the tanks carried, or every kind for a creative player carrying none. Both
     * sides.
     */
    public static Set<VaporKind> choiceKinds(Player player) {
        var carried = carriedKinds(player);

        if (carried.isEmpty() && BLibEntityPredicates.isInvulnerable(player)) {
            return EnumSet.allOf(VaporKind.class);
        }

        return carried;
    }

    /**
     * The reload key, or the trigger on an empty gun (server side). A tank on the gun: remove and purge, then
     * {@code afterPurge}. An empty gun: straight to the new tank, except with a choice to make, where the client has
     * already opened the wheel and the pick arrives separately.
     */
    public static void reload(Player player, ItemStack gun) {
        var level = player.level();

        if (level.isClientSide || !isChemThrower(gun) || player.getCooldowns().isOnCooldown(gun.getItem())) {
            return;
        }

        var kinds = carriedKinds(player);
        var immortal = BLibEntityPredicates.isInvulnerable(player);
        var old = onGun(gun);

        if (kinds.isEmpty() && !immortal) {
            noTank(player);
            return;
        }

        if (old == null) {
            // Several kinds on an empty gun, or creative with no tank: nothing here. The client opens the wheel itself
            // on
            // the reload key, and the trigger must never pop it up.
            if (kinds.size() == 1) {
                loadOrAsk(player, gun, kinds, immortal);
            }

            return;
        }

        int current = gun.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0);
        var maximum = GunData.CHEM_THROWER.maximumAmmunition();
        var onlyTheSame = kinds.size() == 1 && kinds.contains(old) || kinds.isEmpty();

        if (onlyTheSame && current >= maximum * RELOAD_THRESHOLD) {
            player.displayClientMessage(Component.translatable("message.avp.reload_too_early"), true);
            return;
        }

        // Remove + purge: the gun empties now; its old skin stays on through the remove clip.
        gun.set(HumanDataComponents.AMMUNITION.get(), 0);
        gun.set(HumanDataComponents.CHEM_PREVIOUS_VAPOR.get(), old.id());
        gun.set(HumanDataComponents.CHEM_RELOAD_TICK.get(), level.getGameTime());
        GunAnimationEvents.trigger(gun, GunAnimationEvents.CHEM_UNLOAD);
        var removeTicks = removeTicks(level, gun);
        var unloadTicks = removeTicks + PURGE_TICKS;

        player.getCooldowns().addCooldown(gun.getItem(), unloadTicks);

        var start = GunData.CHEM_THROWER.getDefaultFireMode().reloadStartSoundEvent();

        if (start != null) {
            level.playSound(null, player.blockPosition(), start.get(), SoundSource.PLAYERS);
        }

        if (level instanceof ServerLevel serverLevel) {
            purgeJet(serverLevel, player, old, removeTicks);
        }

        ownAnimator(player, gun);
        watch(player, gun, level.getGameTime() + unloadTicks);
        ServerScheduler.schedule(() -> afterPurge(player, gun), Duration.ofMillis(unloadTicks * 50L));
    }

    /** The reload carries on while the gun is in either hand: one in the off hand used to count as switched away. */
    private static boolean holds(Player player, ItemStack gun) {
        return player.getMainHandItem() == gun || player.getOffhandItem() == gun;
    }

    /**
     * Follows a reload tick by tick. If the gun that started it leaves the hand (another item, another chem thrower,
     * moved, death), the reload is called off: see {@link #cancel}.
     */
    private static void watch(Player player, ItemStack gun, long endTick) {
        var active = new ActiveReload(gun, endTick);
        ACTIVE.put(player, active);
        watchTick(player, active);
    }

    private static void watchTick(Player player, ActiveReload active) {
        ServerScheduler.schedule(() -> {
            if (ACTIVE.get(player) != active) {
                return; // finished, cancelled, or replaced by the next step
            }

            if (player.isRemoved() || !player.isAlive() || !holds(player, active.gun())) {
                cancel(player, active.gun());
                return;
            }

            if (player.level().getGameTime() >= active.endTick()) {
                ACTIVE.remove(player, active);
                return;
            }

            watchTick(player, active);
        }, Duration.ofMillis(50L));
    }

    /**
     * Switched away mid-reload: the gun stays empty for the next reload, the item cooldown comes off (it would lock
     * every chem thrower), the old skin goes and the animation returns to idle. A gun switched away during the insert
     * keeps its new tank.
     */
    private static void cancel(Player player, ItemStack gun) {
        ACTIVE.remove(player);
        player.getCooldowns().removeCooldown(gun.getItem());
        gun.set(HumanDataComponents.CHEM_PREVIOUS_VAPOR.get(), "");
        GunAnimationEvents.trigger(gun, GunAnimationEvents.NONE);
    }

    /**
     * Each gun animates on the animator found by its stack's animation id, and a copied stack shares that id. The
     * reloading gun gets a fresh id if another carried stack shares it.
     */
    private static void ownAnimator(Player player, ItemStack gun) {
        var idType = com.blib.mod.common.registry.init.BLibDataComponents.AZ_ID.get();
        var id = gun.get(idType);

        if (id == null) {
            return;
        }

        var inventory = player.getInventory();

        for (var slot = 0; slot < inventory.getContainerSize(); slot++) {
            var other = inventory.getItem(slot);

            if (other != gun && !other.isEmpty() && id.equals(other.get(idType))) {
                gun.set(idType, java.util.UUID.randomUUID());
                return;
            }
        }
    }

    /** The purge has finished. Only continues if the player still holds the same empty chem thrower. */
    private static void afterPurge(Player player, ItemStack gun) {
        var active = ACTIVE.get(player);

        // Only the gun that started this reload, still in the hand (the watch already called it off otherwise).
        if (player.isRemoved() || !player.isAlive() || !holds(player, gun) || active == null || active.gun() != gun) {
            return;
        }

        ACTIVE.remove(player);

        if (!isChemThrower(gun) || onGun(gun) != null) {
            return;
        }

        loadOrAsk(player, gun, carriedKinds(player), BLibEntityPredicates.isInvulnerable(player));
    }

    /**
     * An empty gun: one kind carried - load it; several - open the wheel; none - stays empty (creative: the wheel of
     * every kind, after a purge).
     */
    private static void loadOrAsk(Player player, ItemStack gun, Set<VaporKind> kinds, boolean immortal) {
        if (kinds.size() == 1) {
            insert(player, gun, kinds.iterator().next());
        } else if (kinds.size() >= 2) {
            if (player instanceof ServerPlayer serverPlayer) {
                Human.MOD.networking().sendToClient(serverPlayer, S2COpenChemWheelPayload.INSTANCE);
            }
        } else if (immortal && player instanceof ServerPlayer serverPlayer) {
            // Creative with no tank: pick any kind from the wheel, free.
            Human.MOD.networking().sendToClient(serverPlayer, S2COpenChemWheelPayload.INSTANCE);
        }
    }

    /**
     * The insert: the chosen tank goes on an empty gun, from the wheel or as the only kind carried. Server side;
     * refuses a tank the player lacks, a gun that is not empty, or one mid-reload.
     */
    public static void insert(Player player, ItemStack gun, VaporKind chosen) {
        var level = player.level();

        if (level.isClientSide || !isChemThrower(gun) || onGun(gun) != null || player.getCooldowns().isOnCooldown(gun.getItem())) {
            return;
        }

        var immortal = BLibEntityPredicates.isInvulnerable(player);
        var source = findTank(player, chosen);

        if (source.isEmpty() && !immortal) {
            noTank(player);
            return;
        }

        if (!immortal) {
            // The tank is used up; nothing returned.
            source.shrink(1);
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
        }

        gun.set(HumanDataComponents.AMMUNITION.get(), VaporKind.PER_TANK);
        gun.set(HumanDataComponents.CHEM_VAPOR.get(), chosen.id());
        gun.set(HumanDataComponents.CHEM_PREVIOUS_VAPOR.get(), "");
        gun.set(HumanDataComponents.CHEM_RELOAD_TICK.get(), level.getGameTime());
        GunAnimationEvents.trigger(gun, GunAnimationEvents.CHEM_INSERT);
        var insertTicks = insertTicks(level, gun);

        player.getCooldowns().addCooldown(gun.getItem(), insertTicks);
        ownAnimator(player, gun);
        watch(player, gun, level.getGameTime() + insertTicks);

        var finish = GunData.CHEM_THROWER.getDefaultFireMode().reloadFinishSoundEvent();

        if (finish != null) {
            ServerScheduler.schedule(() -> {
                if (player.isAlive() && holds(player, gun)) {
                    level.playSound(null, player.blockPosition(), finish.get(), SoundSource.PLAYERS);
                }
            }, Duration.ofMillis(insertTicks * 50L));
        }
    }

    /** Where the gun is during the purge clip, from the eye: ahead, to the side (negative = left), up. */
    private static final double PURGE_FORWARD = 0.7D;

    private static final double PURGE_SIDEWAYS = -0.15D;

    private static final double PURGE_UP = -0.12D;

    /**
     * While the purge clip plays, a short jet of the old vapor's colour leaves the gun's side. Sent from the server so
     * everyone nearby sees it; re-aimed each tick, stopping if the player dies or puts the gun away.
     */
    private static void purgeJet(ServerLevel level, Player player, VaporKind vapor, int removeTicks) {
        // The old vapor's own near-the-nozzle style, small and quick - a short jet, not a cloud.
        var options = com.human.common.gameplay.vapor.VaporParticleOptions.of(
            vapor,
            com.human.common.gameplay.vapor.VaporLook.of(vapor).near(),
            0.25F,
            0.8F,
            14
        );

        for (var tick = 0; tick < PURGE_TICKS; tick += 2) {
            ServerScheduler.schedule(() -> {
                var holding = isChemThrower(player.getMainHandItem()) || isChemThrower(player.getOffhandItem());

                // Logged out, died, changed dimension or put the gun away: the jet stops.
                if (player.isRemoved() || !player.isAlive() || player.level() != level || !holding) {
                    return;
                }

                // Starts where the purge clip holds the gun (left of the crosshair, just below the eye line) and blows
                // out of
                // its far side. Camera-relative, so it follows the look up or down.
                var look = player.getLookAngle();
                var yaw = Math.toRadians(player.getYRot());
                var right = new Vec3(-Math.cos(yaw), 0.0D, -Math.sin(yaw));
                var up = right.cross(look).normalize();
                var origin = player.getEyePosition()
                    .add(look.scale(PURGE_FORWARD))
                    .add(right.scale(PURGE_SIDEWAYS))
                    .add(up.scale(PURGE_UP));
                var out = right.scale(-1.0D).add(look.scale(0.45D)).add(up.scale(0.2D)).normalize();

                // A short jet: dust along a line out of the gun's side, thickest at the gun.
                for (var step = 0; step < 6; step++) {
                    var distance = 0.15D + step * 0.22D;
                    var point = origin.add(out.scale(distance));
                    var spread = 0.03D + step * 0.025D;

                    level.sendParticles(options, point.x, point.y, point.z, 2, spread, spread, spread, 0.0D);
                }
            }, Duration.ofMillis((removeTicks + tick) * 50L));
        }
    }

    /** A tank of this vapor on the player - the inventory (hotbar first), then the offhand. EMPTY if none. */
    private static ItemStack findTank(Player player, VaporKind kind) {
        var inventory = player.getInventory();

        for (var stack : inventory.items) {
            if (VaporKind.fromTank(stack) == kind) {
                return stack;
            }
        }

        for (var stack : inventory.offhand) {
            if (VaporKind.fromTank(stack) == kind) {
                return stack;
            }
        }

        return ItemStack.EMPTY;
    }

    /**
     * The trigger pulled on an empty gun, client side (from GunInputHandler). With a choice to make, nothing opens: the
     * wheel only comes up on the reload key, so it just says to press it.
     */
    public static void onEmptyClient(Player player, ItemStack gun) {
        if (needsChoice(player)) {
            player.displayClientMessage(Component.translatable("message.avp_human.chem_thrower.choose"), true);
        }
    }
}
