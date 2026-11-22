package com.human.mixin.client;

import com.human.client.effect.NukeClientEffects;
import com.human.client.effect.VoxelGunEffects;
import com.human.client.input.GunInputHandler;
import com.human.client.targeting.SmartTargetingClient;
import com.human.common.gameplay.item.gun.targeting.SmartTargeting;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public class MixinMinecraft_GunControls {

    @Inject(method = "tick", at = @At("RETURN"))
    private void avp_human$tickClientEffects(CallbackInfo callbackInfo) {
        NukeClientEffects.clientTick((Minecraft) (Object) this);
        VoxelGunEffects.clientTick((Minecraft) (Object) this);
        // ⚠ ONCE PER GAME TICK, NOT PER FRAME. The scan does entity lookups and line-of-sight tests; the renderer
        // re-projects whatever this chose every frame, so the boxes still move smoothly at any frame rate.
        SmartTargetingClient.clientTick((Minecraft) (Object) this);
    }

    /**
     * Stops the use button doing its normal job while a smart weapon is held, because the tracker has taken it.
     * <p>
     * ⚠⚠ WITHOUT THIS, RETARGETING ALSO FIRES THE VANILLA USE ACTION - eating food, placing blocks from the off hand,
     * opening whatever is under the crosshair. The retarget input reads the key; this is what stops the key ALSO
     * meaning what it usually means.
     * </p>
     * <p>
     * ⚠ GATED ON HAVING A TRACKER, NOT ON HOLDING A GUN. Every other gun keeps its normal right-click behaviour -
     * including aim-down-sights, which is exactly why the retarget binding belongs on the targeting profile rather than
     * being assumed for all of them.
     * </p>
     */
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void avp_human$cancelUseWhileTracking(CallbackInfo callbackInfo) {
        var minecraft = (Minecraft) (Object) this;

        if (minecraft.player != null && SmartTargeting.hasTracker(minecraft.player.getMainHandItem())) {
            // [stated] Nov 2: "the smartgun wont mount at all" - this cancel swallowed the click before the weapon rack
            // ever saw it. Aimed at a rack, the click goes through (the gun leaves the hand when it mounts, so there is
            // no retarget to conflict with); everywhere else the tracker keeps the use button.
            if (
                minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit
                    && hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK
                    && minecraft.level != null
                    && minecraft.level.getBlockState(hit.getBlockPos())
                        .getBlock() instanceof com.human.common.gameplay.cosmetic.CosmeticBlock rack
                    && com.human.common.gameplay.cosmetic.CosmeticModelTables.SLOTS.containsKey(rack.design().id())
            ) {
                return;
            }

            // [stated] Nov 18 - the retarget button on a controller: Controllable presses "use" through this request,
            // never through the key, so the tracker is told the button is down from here.
            SmartTargetingClient.noteUseRequested();
            callbackInfo.cancel();
        }
    }

    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void avp_human$cancelGunStartAttack(CallbackInfoReturnable<Boolean> callbackInfo) {
        if (GunInputHandler.isHoldingGun((Minecraft) (Object) this)) {
            callbackInfo.setReturnValue(false);
        }
    }

    /**
     * Fires the held gun, and stops vanilla swinging at the same time.
     * <p>
     * ⚠⚠ THE FIRING USED TO RUN FROM {@code handleKeybinds} HEAD READING THE KEY DIRECTLY, AND THAT BROKE CONTROLLERS.
     * The {@code attack} parameter here is vanilla's fully-resolved attack signal, which is where Controllable (and any
     * other input mod) injects its controller button - patching the {@code isDown()} call inside the argument
     * expression rather than the KeyMapping. Reading the key ourselves bypassed all of it.
     */
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void avp_human$cancelGunContinueAttack(boolean attack, CallbackInfo callbackInfo) {
        var minecraft = (Minecraft) (Object) this;

        GunInputHandler.tick(minecraft, attack);

        if (GunInputHandler.isHoldingGun(minecraft)) {
            callbackInfo.cancel();
        }
    }
}
