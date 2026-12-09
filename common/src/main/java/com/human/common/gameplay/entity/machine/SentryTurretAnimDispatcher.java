package com.human.common.gameplay.entity.machine;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import net.minecraft.world.entity.Entity;

public class SentryTurretAnimDispatcher {

    private static final AzCommand<Entity> IDLE_COMMAND = AzCommand.<Entity>idempotent()
        .play(AzTarget.track("base_controller"), "animation.idle", AzPlayBehaviors.LOOP)
        .build();

    private static final AzCommand<Entity> UNPOWERED_COMMAND = AzCommand.<Entity>idempotent()
        .play(AzTarget.track("base_controller"), "animation.unpowered", AzPlayBehaviors.HOLD_ON_LAST_FRAME)
        .build();

    private static final AzCommand<Entity> FIRING_COMMAND = AzCommand.<Entity>idempotent()
        .play(AzTarget.track("base_controller"), "animation.firing", AzPlayBehaviors.LOOP)
        .build();

    /** Clip ids synced to clients: {@link #IDLE}, {@link #UNPOWERED} or {@link #FIRING}. */
    public static final byte IDLE = 0;

    public static final byte UNPOWERED = 1;

    public static final byte FIRING = 2;

    private final SentryTurret turret;

    /** Client only: the clip last started, so a clip is started once when it changes, not every tick. */
    private byte applied = -1;

    public SentryTurretAnimDispatcher(SentryTurret turret) {
        this.turret = turret;
    }

    // BLib animation commands only play on the client, so the server only records which clip it wants in synced entity
    // data (sent when it changes) and each client starts that clip itself.

    public void idle() {
        turret.setAnimState(IDLE);
    }

    public void unpowered() {
        turret.setAnimState(UNPOWERED);
    }

    public void firing() {
        turret.setAnimState(FIRING);
    }

    /** Client tick: start the clip the server asked for, if it changed. Idle (flash hidden) from the first tick. */
    public void applyOnClient() {
        var wanted = turret.getAnimState();

        if (wanted == applied) {
            return;
        }

        // BLib silently drops a command before the entity has an animator (made on first render), so it only counts as
        // sent once there is one, and is retried every tick until then.
        if (com.blib.internal.client.animation.AzAnimatorAccessor.getOrNull(turret) == null) {
            return;
        }

        applied = wanted;

        switch (wanted) {
            case UNPOWERED -> UNPOWERED_COMMAND.dispatchForEntity(turret);
            case FIRING -> FIRING_COMMAND.dispatchForEntity(turret);
            default -> IDLE_COMMAND.dispatchForEntity(turret);
        }
    }
}
