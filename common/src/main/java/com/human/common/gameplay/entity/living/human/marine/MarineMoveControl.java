package com.human.common.gameplay.entity.living.human.marine;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * A move control that allows strafing at a chosen speed.
 * <p>
 * Vanilla's {@link MoveControl#strafe(float, float)} hardcodes a speed modifier of 0.25, which suits a skeleton
 * circling its target and is far too slow for a marine trying to open up ground against something charging it. This
 * subclass exists purely to let the caller pick that modifier.
 * <p>
 * Strafing is the only movement mode that leaves {@code yRot} alone. MOVE_TO turns the body toward its waypoint every
 * tick and derives movement from the resulting yaw, so a mob using it cannot move in one direction while facing another
 * - which is exactly what a fighting withdrawal is.
 * <p>
 * Dec 4 - ⚠ a speed modifier means something different to the two modes, and this now evens them out. [stated] "it
 * looks like the marines are moving faster than normal too". Walking to a point, a mob's push each tick is its speed
 * times its forward input - and vanilla sets that input to the speed as well ({@code Mob.setSpeed}), so the mob ends up
 * moving at 2.16 x speed squared blocks a tick. Strafing, vanilla feeds the caller's inputs in raw, and a marine's were
 * a full 1.0: 2.16 x speed. With a marine's speed as it then was (0.417) that made a backpedal at "1.15" 20.7 blocks a
 * second where a run to a point at the same 1.15 is 9.9, a stand-off at "0.8" 14.4 where it should be 4.8, and a
 * sidestep 18.0 where a run is 7.5. The inputs are now scaled down to the speed, as walking does, so a modifier gives
 * the same pace either way. (Measured from Mob.setSpeed, MoveControl.tick and Entity.getInputVector's bytecode, not
 * assumed.)
 * </p>
 */
public class MarineMoveControl extends MoveControl {

    public MarineMoveControl(Mob mob) {
        super(mob);
    }

    public void strafe(float forward, float strafe, double speedModifier) {
        var length = (float) Math.sqrt(forward * forward + strafe * strafe);

        if (length > 1.0E-4F) {
            // The direction the caller asked for, at the input size a walk at this modifier would have.
            var size = (float) (speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED)) / length;

            forward *= Math.min(1.0F / length, size);
            strafe *= Math.min(1.0F / length, size);
        }

        super.strafe(forward, strafe);

        this.speedModifier = speedModifier;
    }
}
