package com.human.client.sound;

import com.human.common.gameplay.quarry.QuarryTerminalBlockEntity;
import com.human.common.registry.init.HumanSoundEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The quarry's three working loops, each placed on its part of the machine and moved with it every tick: BIT at the
 * bottom of the cutter (it falls away into the pit as it digs), HEAD at the drill head on its gantry, and ARMS at the
 * head only while it travels to the next chunk. BIT and HEAD play while the terminal is WORKING; each stops when the
 * quarry stops, is broken or the player moves beyond {@link #RANGE}. The clips are seamless ten-second loops. Played at
 * volume {@value #VOLUME}, heard out to about {@code 16 x volume} blocks.
 */
public class QuarryDrillSound extends AbstractTickableSoundInstance {

    public enum Part {
        BIT,
        HEAD,
        ARMS
    }

    private static final float VOLUME = 2.0F;

    /** Beyond this the loop is stopped outright rather than left playing silently. */
    private static final double RANGE = 40.0D;

    private static final Map<QuarryTerminalBlockEntity, Map<Part, QuarryDrillSound>> PLAYING = new WeakHashMap<>();

    private static java.lang.ref.WeakReference<net.minecraft.world.level.Level> lastLevel = new java.lang.ref.WeakReference<>(null);

    private static int pruneCounter;

    /** Calls to {@link #ensure} between prunes of finished entries (it runs every frame per drawn quarry). */
    private static final int PRUNE_INTERVAL = 200;

    private final QuarryTerminalBlockEntity terminal;

    private final Part part;

    private QuarryDrillSound(QuarryTerminalBlockEntity terminal, Part part) {
        super(
            switch (part) {
                case BIT -> HumanSoundEvents.QUARRY_DRILL.get();
                case HEAD -> HumanSoundEvents.QUARRY_DRILL_HEAD.get();
                case ARMS -> HumanSoundEvents.QUARRY_ARMS.get();
            },
            SoundSource.BLOCKS,
            SoundInstance.createUnseededRandom()
        );
        this.terminal = terminal;
        this.part = part;
        this.looping = true;
        this.delay = 0;
        this.volume = VOLUME;
        this.pitch = 1.0F;
        moveTo(where(terminal, part));
    }

    /**
     * Called by the quarry's renderer every frame: starts each loop this quarry should be playing and is not yet.
     */
    public static void ensure(QuarryTerminalBlockEntity terminal) {
        // Each sound holds its terminal, the map's own key, so the weak map never let go of one: every terminal ever
        // drawn, and with it the old client world after leaving, stayed in memory. Entries for terminals that are gone
        // are dropped here, and the whole map when the world changes.
        var level = terminal.getLevel();

        if (level != lastLevel.get()) {
            PLAYING.clear();
            lastLevel = new java.lang.ref.WeakReference<>(level);
        }

        if (++pruneCounter >= PRUNE_INTERVAL) {
            pruneCounter = 0;
            PLAYING.entrySet()
                .removeIf(
                    entry -> entry.getKey().isRemoved()
                        || entry.getValue().values().stream().allMatch(QuarryDrillSound::isStopped)
                );
        }

        var sounds = PLAYING.computeIfAbsent(terminal, key -> new EnumMap<>(Part.class));

        for (var part : Part.values()) {
            var playing = sounds.get(part);

            // A loop the sound engine refused (out of channels) or dropped (a sound reload) never stops itself, so the
            // engine's own view decides; otherwise that part stayed silent for good.
            if (playing != null && !playing.isStopped() && Minecraft.getInstance().getSoundManager().isActive(playing)) {
                continue;
            }

            if (!shouldPlay(terminal, part)) {
                continue;
            }

            var sound = new QuarryDrillSound(terminal, part);
            sounds.put(part, sound);
            Minecraft.getInstance().getSoundManager().play(sound);
        }
    }

    @Override
    public void tick() {
        if (!shouldPlay(terminal, part)) {
            stop();
            return;
        }

        moveTo(where(terminal, part));
    }

    private void moveTo(Vec3 at) {
        this.x = at.x;
        this.y = at.y;
        this.z = at.z;
    }

    /** The bit: the bottom of the cutter, under the head and as far down as it has dug. The head: the head itself. */
    private static Vec3 where(QuarryTerminalBlockEntity terminal, Part part) {
        var head = terminal.shownHead();

        return part == Part.BIT ? head.subtract(0.0D, terminal.shownDepth(), 0.0D) : head;
    }

    /**
     * The carriage is travelling (the cutter rises first, then the head moves). Advances the shown position by elapsed
     * time so the sound keeps track while the quarry is out of view; being time-based, the renderer's calls don't
     * double it.
     */
    private static boolean armsMoving(QuarryTerminalBlockEntity terminal) {
        terminal.animate(0.0F);

        var shown = terminal.shownHead();
        var target = terminal.headPosition();
        var travelling = Math.abs(target.x - shown.x) > 1.0E-3D || Math.abs(target.z - shown.z) > 1.0E-3D;

        return travelling && terminal.shownDepth() <= 1.0E-3D;
    }

    private static boolean shouldPlay(QuarryTerminalBlockEntity terminal, Part part) {
        var player = Minecraft.getInstance().player;

        if (terminal.isRemoved() || terminal.getLevel() == null || player == null || player.level() != terminal.getLevel()) {
            return false;
        }

        if (part == Part.ARMS) {
            if (!armsMoving(terminal)) {
                return false;
            }
        } else if (terminal.screen() != QuarryTerminalBlockEntity.Screen.WORKING) {
            return false;
        }

        return player.position().distanceToSqr(where(terminal, part)) <= RANGE * RANGE;
    }
}
