package com.human.common.gameplay.entity.living.human;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * A slow scramble up the side of a water-filled pit for marines (and any human NPC) that would otherwise be trapped: a
 * 0.6 step and a one-block water jump cannot clear a two-block lip. The human uses the swimming pose and stroke, whose
 * 0.6-tall box fits a narrow gap, and is pushed over the lip at the top. Water only: on land every marine would scale
 * every low wall it bumped.
 */
public final class HumanWallScramble {

    /** Blocks per tick - "very slowly": a two-block bank takes about two and a half seconds. */
    private static final double CLIMB_SPEED = 0.04;

    /** Sideways press into the wall while climbing, so contact holds. */
    private static final double HUG_SPEED = 0.03;

    /** Push over the lip once the feet clear it. */
    private static final double OVER_SPEED = 0.25;

    /** Lowest lip (above the feet) this handles - one block is the water jump's job. */
    private static final int MIN_LIP_HEIGHT = 2;

    /**
     * The lowest lip a stuck human climbs. The water hop only happens when something walks it into the bank, so an idle
     * marine beside a one-block bank climbs it once stuck for the full window.
     */
    private static final int MIN_STUCK_LIP_HEIGHT = 1;

    /** Highest lip this handles; anything taller is not a pit bank. */
    private static final int MAX_LIP_HEIGHT = 4;

    /** A standing human is 1.8 tall: two clear blocks on top of the lip. */
    private static final int STANDING_HEADROOM = 2;

    /** How long a human must have been in water, unable to leave, before it starts looking for a bank to climb. */
    private static final int STUCK_TICKS_BEFORE_SEARCH = 60;

    /** The search is cheap but not free; once a second is plenty for a stranded human. */
    private static final int SEARCH_INTERVAL_TICKS = 20;

    private static final Map<AbstractHuman, Scramble> ACTIVE = new WeakHashMap<>();

    /** How far (squared) a human must drift during the stuck window to count as still getting somewhere. */
    private static final double STUCK_DRIFT_SQUARED = 2.0 * 2.0;

    private static final Map<AbstractHuman, StuckWindow> STUCK = new WeakHashMap<>();

    /**
     * A failed scramble rests the human for a while before it may retry, so a bank it cannot top (an ice wall, a
     * blocked lip) does not keep it climbing in place forever.
     */
    private static final Map<AbstractHuman, Long> FAILED_UNTIL = new WeakHashMap<>();

    private static final long FAILED_SCRAMBLE_REST_TICKS = 200L;

    private HumanWallScramble() {
        throw new UnsupportedOperationException();
    }

    /** Whether this human is mid-scramble; the water movement holds the swimming pose while it is. */
    public static boolean isScrambling(AbstractHuman human) {
        return ACTIVE.containsKey(human);
    }

    /** Server only, from {@code AbstractHuman.customServerAiStep}, so a netted or NoAI human never scrambles. */
    public static void tick(AbstractHuman human) {
        var scramble = ACTIVE.get(human);

        if (scramble != null) {
            continueScramble(human, scramble);
            return;
        }

        // A scramble that ended any other way must not leave the client drawing the climb pose.
        if (human.scrambleDirection.get() >= 0) {
            human.scrambleDirection.set(-1);
        }

        if (!human.isInWater() || human.isPassenger() || isMeantToBeInWater(human)) {
            STUCK.remove(human);
            return;
        }

        var restUntil = FAILED_UNTIL.get(human);

        if (restUntil != null) {
            if (human.level().getGameTime() < restUntil) {
                return;
            }

            FAILED_UNTIL.remove(human);
        }

        var stuckTicks = trackStuckWindow(human);

        // Two triggers: pushing into the bank right now, or having stopped trying (its path ran out against the wall
        // and it is just floating).
        Direction direction = null;
        Integer lipTop = null;

        if (human.horizontalCollision) {
            direction = Direction.fromYRot(human.getYRot());
            lipTop = findLipTop(human, direction, MIN_LIP_HEIGHT);
        }

        if (lipTop == null && stuckTicks >= STUCK_TICKS_BEFORE_SEARCH && stuckTicks % SEARCH_INTERVAL_TICKS == 0) {
            for (var candidate : Direction.Plane.HORIZONTAL) {
                var top = findLipTop(human, candidate, MIN_STUCK_LIP_HEIGHT);

                if (top != null) {
                    direction = candidate;
                    lipTop = top;
                    break;
                }
            }
        }

        if (lipTop == null) {
            return;
        }

        var height = lipTop - human.getY();
        var maxTicks = (int) Math.ceil(height / CLIMB_SPEED) + 40;
        ACTIVE.put(human, new Scramble(direction, lipTop, human.tickCount + maxTicks));
        human.scrambleDirection.set(direction.get2DDataValue());
        continueScramble(human, ACTIVE.get(human));
    }

    private static void continueScramble(AbstractHuman human, Scramble scramble) {
        // Out of the water and standing means done, whatever the height check says, so the climb pose always clears.
        if (human.tickCount > scramble.endTick) {
            // Timed out below the lip: this wall beat it. Rest before the next try (see FAILED_UNTIL).
            FAILED_UNTIL.put(human, human.level().getGameTime() + FAILED_SCRAMBLE_REST_TICKS);
            end(human);
            return;
        }

        if (human.isPassenger() || (!human.isInWater() && human.onGround())) {
            end(human);
            return;
        }

        // Facing is re-asserted every tick server side too: the body follows the head's look target. The client draws
        // the synced wall direction regardless (HumanEntityModelRenderer).
        var yaw = scramble.direction.toYRot();
        human.setYRot(yaw);
        human.yBodyRot = yaw;
        human.setYHeadRot(yaw);
        // The look control runs after this and would swing the head back; give it the wall to look at.
        human.getLookControl()
            .setLookAt(
                human.getX() + scramble.direction.getStepX(),
                human.getEyeY() + 0.5,
                human.getZ() + scramble.direction.getStepZ()
            );

        var dx = scramble.direction.getStepX();
        var dz = scramble.direction.getStepZ();

        if (human.getY() < scramble.lipTop + 0.05) {
            human.setDeltaMovement(dx * HUG_SPEED, CLIMB_SPEED, dz * HUG_SPEED);
        } else {
            human.setDeltaMovement(dx * OVER_SPEED, 0.05, dz * OVER_SPEED);
            end(human);
            STUCK.remove(human);
        }

        human.hasImpulse = true;
        human.fallDistance = 0.0F;
    }

    /**
     * The cases where climbing out is wrong: a hired marine mirroring its leader in the water (HumanWaterMovement), or
     * one fighting something that is itself in the water. Neither is trapped.
     */
    private static boolean isMeantToBeInWater(AbstractHuman human) {
        var leader = human.getWaterMovementLeaderOrNull();

        if (leader != null && leader.isInWater()) {
            return true;
        }

        var target = human.getTarget();

        return target != null && target.isAlive() && target.isInWater();
    }

    /**
     * {@return how long this human has been in the water without getting anywhere} Ticks since it last drifted two
     * blocks; time in water alone would pull out any human that simply swam.
     */
    private static int trackStuckWindow(AbstractHuman human) {
        var window = STUCK.get(human);

        if (window == null || human.distanceToSqr(window.anchorX, human.getY(), window.anchorZ) > STUCK_DRIFT_SQUARED) {
            window = new StuckWindow(human.getX(), human.getZ());
            STUCK.put(human, window);
        }

        return ++window.ticks;
    }

    private static final class StuckWindow {

        private final double anchorX;

        private final double anchorZ;

        private int ticks;

        private StuckWindow(double anchorX, double anchorZ) {
            this.anchorX = anchorX;
            this.anchorZ = anchorZ;
        }
    }

    private static void end(AbstractHuman human) {
        ACTIVE.remove(human);
        human.scrambleDirection.set(-1);
    }

    /**
     * {@return the Y of the bank's top in {@code direction}, or null when that side is not a climbable bank} The column
     * beside the body must be solid from the feet to the top, and the top dry with standing room, between
     * {@code minimumLipHeight} and {@value #MAX_LIP_HEIGHT} blocks above the feet.
     */
    private static @Nullable Integer findLipTop(AbstractHuman human, Direction direction, int minimumLipHeight) {
        var level = human.level();
        var feet = human.blockPosition();
        var column = feet.relative(direction);

        if (level.getBlockState(column).getCollisionShape(level, column).isEmpty()) {
            return null; // open water or air beside it - not a wall
        }

        for (var height = 1; height <= MAX_LIP_HEIGHT; height++) {
            var pos = column.above(height);

            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                continue;
            }

            // First open block up the wall: the bank's top is the block below it.
            if (height < minimumLipHeight || !isOpenAndDry(human, pos, STANDING_HEADROOM)) {
                return null;
            }

            return pos.getY();
        }

        return null;
    }

    private static boolean isOpenAndDry(AbstractHuman human, BlockPos base, int headroom) {
        var level = human.level();

        for (var i = 0; i < headroom; i++) {
            var pos = base.above(i);

            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() || !level.getFluidState(pos).isEmpty()) {
                return false;
            }
        }

        return true;
    }

    private record Scramble(
        Direction direction,
        int lipTop,
        int endTick
    ) {}
}
