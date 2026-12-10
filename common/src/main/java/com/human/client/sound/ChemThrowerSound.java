package com.human.client.sound;

import com.human.common.registry.init.HumanSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/**
 * The chem thrower's spray: a start clip (0.6 s rise), this loop, and a stop clip (0.8 s fall), driven by the blast
 * packets the server sends each tick a chem thrower fires, so players and marines sound the same on every client. The
 * loop fades in under the start; after {@value #RELEASE_TICKS} ticks without a blast it stops and the stop clip plays.
 * One loop per shooter; all three follow the shooter.
 */
public class ChemThrowerSound extends AbstractTickableSoundInstance {

    /** The start clip's rise. The loop comes in under its end. */
    private static final int START_TICKS = 12;

    /** The loop is blended up over this many ticks as the start finishes. */
    private static final int BLEND_TICKS = 3;

    /** No blast for this long counts as letting go - a little slack for a late packet. */
    private static final int RELEASE_TICKS = 4;

    private static final float VOLUME = 1.0F;

    private static final Map<Integer, ChemThrowerSound> ACTIVE = new HashMap<>();

    /** The world the map's entries belong to; entity ids mean nothing in another one. */
    private static java.lang.ref.WeakReference<net.minecraft.client.multiplayer.ClientLevel> activeLevel =
        new java.lang.ref.WeakReference<>(null);

    private final Entity shooter;

    private final SoundInstance start;

    private long lastBlast;

    private int age;

    private ChemThrowerSound(Entity shooter, SoundInstance start, long now) {
        super(HumanSoundEvents.WEAPON_CHEM_THROWER_LOOP.get(), shooter.getSoundSource(), SoundInstance.createUnseededRandom());
        this.shooter = shooter;
        this.start = start;
        this.lastBlast = now;
        this.looping = true;
        this.delay = 0;
        this.volume = 0.0F;
        this.pitch = 1.0F;
        follow();
    }

    /** One tick of a blast from {@code shooterId}, seen on this client. */
    public static void onBlast(int shooterId) {
        var minecraft = Minecraft.getInstance();
        var level = minecraft.level;

        if (level == null) {
            return;
        }

        if (level != activeLevel.get()) {
            ACTIVE.clear();
            activeLevel = new java.lang.ref.WeakReference<>(level);
        }

        var now = level.getGameTime();
        var playing = ACTIVE.get(shooterId);

        // A loop the sound engine refused or dropped never stops itself; start a new one rather than staying silent.
        if (playing != null && !playing.isStopped() && minecraft.getSoundManager().isActive(playing)) {
            playing.lastBlast = now;
            return;
        }

        var shooter = level.getEntity(shooterId);

        if (shooter == null) {
            return;
        }

        var start = oneShot(HumanSoundEvents.WEAPON_CHEM_THROWER_START.get(), shooter);
        var loop = new ChemThrowerSound(shooter, start, now);

        ACTIVE.put(shooterId, loop);
        minecraft.getSoundManager().play(start);
        minecraft.getSoundManager().play(loop);
    }

    @Override
    public void tick() {
        var level = Minecraft.getInstance().level;

        if (level == null || shooter.isRemoved() || shooter.level() != level) {
            finish(false);
            return;
        }

        if (level.getGameTime() - lastBlast > RELEASE_TICKS) {
            finish(true);
            return;
        }

        age++;
        this.volume = VOLUME * Mth.clamp((age - (START_TICKS - BLEND_TICKS)) / (float) BLEND_TICKS, 0.0F, 1.0F);
        follow();
    }

    /** Silent at first on purpose: without this the sound engine would skip a sound that starts at volume 0. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    /**
     * Runs inside {@link #tick} while the sound engine walks its ticking list, so starting a sound here would throw
     * ConcurrentModificationException. Only this loop stops itself here; the start cut-off and fade-out are handed to
     * the client to run after the sound engine's tick.
     */
    private void finish(boolean fadeOut) {
        stop();
        ACTIVE.remove(shooter.getId(), this);

        var minecraft = Minecraft.getInstance();
        var playFadeOut = fadeOut && !shooter.isRemoved();

        minecraft.tell(() -> {
            minecraft.getSoundManager().stop(start);

            if (playFadeOut && !shooter.isRemoved()) {
                minecraft.getSoundManager().play(oneShot(HumanSoundEvents.WEAPON_CHEM_THROWER_STOP.get(), shooter));
            }
        });
    }

    private void follow() {
        this.x = shooter.getX();
        this.y = shooter.getEyeY() - 0.3D;
        this.z = shooter.getZ();
    }

    private static SoundInstance oneShot(SoundEvent sound, Entity shooter) {
        return new EntityBoundSoundInstance(sound, shooter.getSoundSource(), VOLUME, 1.0F, shooter, shooter.getRandom().nextLong());
    }
}
