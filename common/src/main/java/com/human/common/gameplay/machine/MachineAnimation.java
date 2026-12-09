package com.human.common.gameplay.machine;

/**
 * A working-front animation played on the machine's own clock. Not an animated block texture: the atlas keeps one frame
 * counter per sprite, so every machine would animate in lockstep. The strips live in {@code textures/machine/}, outside
 * the atlas, and the renderer picks the frame from when that machine started working.
 *
 * @param frameTicks  how long each frame shows, in ticks, top of the strip first
 * @param interpolate blend each frame into the next, as vanilla's {@code "interpolate": true} does
 */
public record MachineAnimation(
    int[] frameTicks,
    boolean interpolate
) {

    public MachineAnimation {
        if (frameTicks.length == 0) {
            throw new IllegalArgumentException("A machine animation needs at least one frame");
        }

        for (var ticks : frameTicks) {
            if (ticks <= 0) {
                throw new IllegalArgumentException("Frame times must be positive");
            }
        }
    }

    public int frameCount() {
        return frameTicks.length;
    }

    public int cycleTicks() {
        var total = 0;

        for (var ticks : frameTicks) {
            total += ticks;
        }

        return total;
    }
}
