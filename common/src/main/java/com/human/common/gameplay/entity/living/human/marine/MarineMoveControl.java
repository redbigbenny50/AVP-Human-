package com.human.common.gameplay.entity.living.human.marine;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

/**
 * A move control that strafes at a chosen speed. Vanilla's strafe hardcodes 0.25, too slow for a marine backing away,
 * and strafing is the only mode that leaves {@code yRot} alone (so it can move one way while facing another). Strafe
 * inputs are scaled to the speed as walking does: vanilla feeds them raw, so the same modifier used to strafe much
 * faster than it walked.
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
