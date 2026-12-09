package com.human.client.targeting;

import com.human.client.render.CameraMatrices;
import com.human.client.render.hud.SmartHudLayout;
import com.human.common.gameplay.item.gun.targeting.GunTargetingProfile;
import com.human.common.gameplay.item.gun.targeting.SmartTargeting;
import com.human.common.registry.tag.HumanEntityTypeTags;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Client-side acquisition: who is in the frame, who is tracked, and how far through the lock we are.
 * <p>
 * This only decides what to draw. If a lock ever grants a combat bonus, the server must re-validate the target on every
 * shot; a trusted client lock would be a free buff. Scanned once per tick, drawn every frame (the renderer re-projects
 * the target so the box moves smoothly).
 */
public final class SmartTargetingClient {

    /** Ticks the button must be held before a press counts as a hold rather than a tap (a quarter second). */
    private static final int HOLD_THRESHOLD_TICKS = 5;

    private static @Nullable LivingEntity target;

    /**
     * The player's choice. It outranks the automatic pick and is held until the target dies, leaves range or the player
     * chooses again; releasing the button does not revert it.
     */
    private static @Nullable LivingEntity manualTarget;

    private static int dwellTicks;

    private static boolean locked;

    private static boolean useWasDown;

    private static int useHeldTicks;

    private static final List<LivingEntity> contacts = new ArrayList<>();

    /**
     * The retarget button also counts as down on any tick the game asked to use the held smart weapon. Controllable
     * (and other input mods) never press {@code keyUse}, they call {@code startUseItem}, which the gun-controls mixin
     * cancels before vanilla's right-click delay, so a held button asks every tick. That runs in {@code Minecraft.tick}
     * before this method, so a request is seen the same tick.
     */
    private static long tickCount;

    private static long useRequestedAt = Long.MIN_VALUE;

    private static boolean useRequestedThisTick;

    /** Called when the game asks to use the held smart weapon (the gun-controls mixin, just before it cancels it). */
    public static void noteUseRequested() {
        useRequestedAt = tickCount;
    }

    public static void clientTick(Minecraft minecraft) {
        useRequestedThisTick = useRequestedAt == tickCount;
        tickCount++;

        var player = minecraft.player;
        var level = minecraft.level;

        // Nor for a spectator, who would otherwise keep the targeting frame and go on locking and firing.
        if (player == null || level == null || !minecraft.options.getCameraType().isFirstPerson() || player.isSpectator()) {
            clear(minecraft, null);
            return;
        }

        var heldStack = player.getMainHandItem();
        var profile = SmartTargeting.resolve(heldStack);

        if (profile == null || !CameraMatrices.isValid()) {
            clear(minecraft, profile);
            return;
        }

        var layout = SmartHudLayout.of(
            profile,
            minecraft.getWindow().getGuiScaledWidth(),
            minecraft.getWindow().getGuiScaledHeight()
        );

        refreshContacts(minecraft, player, profile, layout);

        var previous = target;

        handleRetargetInput(minecraft);
        forgetManualTargetIfGone(player, profile);

        // Manual choice first; the automatic rule is only used when the player has not made one.
        target = manualTarget != null && contacts.contains(manualTarget) ? manualTarget : pickAutomatically();

        applyTargetChange(minecraft, profile, previous);
        advanceDwell(minecraft, profile);
    }

    /**
     * Line of sight is part of acquisition: without it the tracker would see every hostile through terrain. With the
     * frame test it limits contacts to what the player can actually see.
     */
    private static void refreshContacts(Minecraft minecraft, Player player, GunTargetingProfile profile, SmartHudLayout layout) {
        contacts.clear();

        var range = profile.range();
        var searchBox = new AABB(player.position(), player.position()).inflate(range);
        var guiWidth = minecraft.getWindow().getGuiScaledWidth();
        var guiHeight = minecraft.getWindow().getGuiScaledHeight();

        for (var entity : minecraft.level.getEntities(player, searchBox, SmartTargetingClient::isTargetable)) {
            if (!(entity instanceof LivingEntity livingEntity)) {
                continue;
            }

            if (player.distanceTo(livingEntity) > range || !player.hasLineOfSight(livingEntity)) {
                continue;
            }

            var screen = CameraMatrices.project(centerOfMass(livingEntity), guiWidth, guiHeight);

            if (screen != null && layout.contains(screen[0], screen[1])) {
                contacts.add(livingEntity);
            }
        }

        contacts.sort(Comparator.comparingDouble(candidate -> screenScore(minecraft, layout, candidate)));
    }

    /**
     * Tag first, hostility second. The tag lets xenomorphs or predators be targetable without a hard dependency on
     * their mods; {@code Enemy} is the fallback so vanilla hostiles work with no data. Players are never contacts.
     */
    private static boolean isTargetable(Entity entity) {
        if (!(entity instanceof LivingEntity livingEntity) || !livingEntity.isAlive() || livingEntity.isSpectator()) {
            return false;
        }

        if (livingEntity instanceof Player || CloakedTargets.isCloaked(livingEntity)) {
            return false;
        }

        // The exclusion is checked first, so it overrides both the targetable tag and the hostile fallback below.
        if (livingEntity.getType().is(HumanEntityTypeTags.SMART_TARGETING_IGNORED)) {
            return false;
        }

        // The same generic hostile rule the marines use (any monster or boss minus calm neutrals, tamed mobs and
        // captives), so a smart gun locks onto whatever a marine would fight.
        return livingEntity.getType().is(HumanEntityTypeTags.SMART_TARGETABLE)
            || com.human.common.gameplay.entity.living.human.marine.MarineHuntRules.isHostileForTargeting(livingEntity);
    }

    private static double screenScore(Minecraft minecraft, SmartHudLayout layout, LivingEntity candidate) {
        var screen = CameraMatrices.project(
            centerOfMass(candidate),
            minecraft.getWindow().getGuiScaledWidth(),
            minecraft.getWindow().getGuiScaledHeight()
        );

        return screen == null ? Double.MAX_VALUE : layout.distanceFromCenter(screen[0], screen[1]);
    }

    /**
     * The automatic pick sticks too: this only chooses when nothing is tracked. A target still in contacts is kept,
     * whoever picked it, so walking past a nearer xenomorph does not steal the lock.
     * <p>
     * Contacts already encode line of sight, range and the frame test, so dropping out of them (behind a wall, cloaked,
     * out of frame) is what releases the target.
     */
    private static @Nullable LivingEntity pickAutomatically() {
        if (target != null && contacts.contains(target)) {
            return target;
        }

        return contacts.isEmpty() ? null : contacts.getFirst();
    }

    /**
     * Two gestures on one button. Tap steps to the next contact by how central it is; hold makes the target follow
     * whatever is nearest the crosshair until release. Either way the result sticks.
     * <p>
     * A tap is detected on release, since a press alone cannot be told apart from the start of a hold.
     */
    private static void handleRetargetInput(Minecraft minecraft) {
        var down = isRetargetDown(minecraft);

        if (down) {
            useHeldTicks++;
            useWasDown = true;

            if (useHeldTicks >= HOLD_THRESHOLD_TICKS && !contacts.isEmpty()) {
                // Contacts are sorted by distance from the reticle, so the nearest is simply the first.
                manualTarget = contacts.getFirst();
            }

            return;
        }

        if (useWasDown) {
            if (useHeldTicks < HOLD_THRESHOLD_TICKS) {
                stepToNextContact();
            }

            useWasDown = false;
        }

        useHeldTicks = 0;
    }

    /**
     * Steps from whatever is currently tracked, not a stored index, which goes stale as soon as a contact dies or
     * leaves the frame.
     */
    private static void stepToNextContact() {
        if (contacts.isEmpty()) {
            return;
        }

        var currentIndex = target == null ? -1 : contacts.indexOf(target);
        manualTarget = contacts.get((currentIndex + 1) % contacts.size());
    }

    /**
     * The manual choice survives loss of sight, but the lock does not: a hidden target drops out of contacts, so
     * nothing is drawn on it and the lock resets. When it comes back into view it is still chosen and the dwell
     * restarts.
     */
    private static void forgetManualTargetIfGone(Player player, GunTargetingProfile profile) {
        if (manualTarget == null) {
            return;
        }

        // Not in contacts means not visible (out of sight, cloaked, out of frame or range), so this releases the lock,
        // not death alone.
        if (!manualTarget.isAlive() || manualTarget.isRemoved() || !contacts.contains(manualTarget)) {
            manualTarget = null;
        }
    }

    private static boolean isRetargetDown(Minecraft minecraft) {
        if (minecraft.screen != null) {
            return false;
        }
        // The keyboard and mouse, or a use request this tick, which is how a controller presses it.
        return (minecraft.mouseHandler.isMouseGrabbed() && minecraft.options.keyUse.isDown()) || useRequestedThisTick;
    }

    private static void applyTargetChange(Minecraft minecraft, GunTargetingProfile profile, @Nullable LivingEntity previous) {
        if (previous == target) {
            return;
        }

        // The falling tone only plays if a lock actually completed; a contact leaving before the circle closed had none
        // to lose.
        if (locked && previous != null) {
            play(minecraft, profile.lockLostSound());
        }

        dwellTicks = 0;
        locked = false;

        if (target != null) {
            play(minecraft, profile.acquireSound());
        }
    }

    private static void advanceDwell(Minecraft minecraft, GunTargetingProfile profile) {
        if (target == null || !target.isAlive()) {
            if (locked) {
                play(minecraft, profile.lockLostSound());
            }

            target = null;
            manualTarget = null;
            dwellTicks = 0;
            locked = false;
            return;
        }

        if (locked) {
            return;
        }

        dwellTicks++;

        if (dwellTicks >= profile.lockDwellTicks()) {
            locked = true;
            play(minecraft, profile.lockSound());
        }
    }

    private static void clear(Minecraft minecraft, @Nullable GunTargetingProfile profile) {
        if (locked && profile != null) {
            play(minecraft, profile.lockLostSound());
        }

        target = null;
        manualTarget = null;
        dwellTicks = 0;
        locked = false;
        useWasDown = false;
        useHeldTicks = 0;
        contacts.clear();
    }

    /**
     * Played at the player, not in the world: a positional sound would let others hear the lock tone and reveal what
     * someone is aiming at.
     */
    private static void play(Minecraft minecraft, net.minecraft.resources.ResourceLocation soundId) {
        var player = minecraft.player;
        var soundEvent = BuiltInRegistries.SOUND_EVENT.get(soundId);

        if (player == null || soundEvent == null || minecraft.level == null) {
            return;
        }

        minecraft.level.playLocalSound(player.getX(), player.getY(), player.getZ(), soundEvent, SoundSource.PLAYERS, 0.8F, 1.0F, false);
    }

    /** Chest height rather than the feet, so the box and the lock circle sit on the mass rather than the ground. */
    public static Vec3 centerOfMass(LivingEntity entity) {
        return entity.position().add(0.0D, entity.getBbHeight() * 0.5D, 0.0D);
    }

    public static @Nullable LivingEntity target() {
        return target;
    }

    public static List<LivingEntity> contacts() {
        return contacts;
    }

    public static boolean isLocked() {
        return locked;
    }

    /** 0..1 through the lock dwell, which the right-hand tick scale and the lock circle both draw from. */
    public static float lockProgress(GunTargetingProfile profile) {
        if (locked) {
            return 1.0F;
        }

        var required = Math.max(1, profile.lockDwellTicks());

        return Math.min(1.0F, dwellTicks / (float) required);
    }

    private SmartTargetingClient() {
        throw new UnsupportedOperationException();
    }
}
