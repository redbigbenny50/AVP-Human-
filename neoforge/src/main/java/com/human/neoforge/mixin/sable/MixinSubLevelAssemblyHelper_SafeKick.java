package com.human.neoforge.mixin.sable;

import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 🚨 Nov 23 SERVER CRASH FIX - "Exception ticking world: java.lang.RuntimeException: Body has been removed".
 * <p>
 * When a Sable ship or contraption breaks apart (SubLevelHeatMapManager.split), each piece is re-assembled into its own
 * sub-level and given the velocity of the one it came from, read by {@code kickFromContainingSubLevel}. Sable's own
 * assembly only does that when the one it came from is still there ({@code containing.isRemoved()} is checked first -
 * read from the Sable 2.0.6 bytecode). The Oritech-Sable Compat mod (0.2.0) REPLACES that whole assembly method and
 * only checks for null, so a piece split off a sub-level whose physics body was already gone asked a removed body for
 * its velocity, and Sable threw - which stops the server.
 * </p>
 * <p>
 * This guards the shared method itself, so it holds whichever mod calls it: if the sub-level the piece came from is
 * removed, or its physics body cannot be read, the piece is simply not given the old velocity. It starts still instead
 * of drifting with the old ship. Nothing else about the split changes.
 * </p>
 * Applied only when Sable is installed ({@code SableMixinPlugin}).
 */
@Mixin(targets = "dev.ryanhcode.sable.api.SubLevelAssemblyHelper", remap = false)
public abstract class MixinSubLevelAssemblyHelper_SafeKick {

    @Unique
    private static long avp_human$lastLogMillis;

    @Inject(
        method = "kickFromContainingSubLevel(Lnet/minecraft/server/level/ServerLevel;Ldev/ryanhcode/sable/sublevel/system/SubLevelPhysicsSystem;Ldev/ryanhcode/sable/api/physics/PhysicsPipeline;Ldev/ryanhcode/sable/sublevel/ServerSubLevel;Ldev/ryanhcode/sable/sublevel/SubLevel;)V",
        at = @At("HEAD"),
        cancellable = true,
        remap = false
    )
    private static void avp_human$skipKickFromRemovedSubLevel(
        ServerLevel level,
        SubLevelPhysicsSystem physicsSystem,
        PhysicsPipeline pipeline,
        ServerSubLevel newSubLevel,
        SubLevel containing,
        CallbackInfo callbackInfo
    ) {
        if (!(containing instanceof ServerSubLevel serverContaining) || serverContaining.isRemoved()) {
            avp_human$log("the sub-level it split from is already removed");
            callbackInfo.cancel();
            return;
        }

        try {
            // The exact read that crashed. A removed body throws here instead of deep inside the split.
            physicsSystem.getPhysicsHandle(serverContaining).getLinearVelocity(new Vector3d());
        } catch (RuntimeException exception) {
            avp_human$log("the physics body it split from is gone (" + exception.getMessage() + ")");
            callbackInfo.cancel();
        }
    }

    /** One line at most every 10 seconds: a large break-up can split dozens of pieces in one tick. */
    @Unique
    private static void avp_human$log(String reason) {
        var now = System.currentTimeMillis();
        if (now - avp_human$lastLogMillis < 10_000L) {
            return;
        }
        avp_human$lastLogMillis = now;
        com.human.Human.LOGGER.warn("Sable split: a piece was not given its parent's velocity - {}. (Prevented a server crash.)", reason);
    }
}
