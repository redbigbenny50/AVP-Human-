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
        // Once per game tick, not per frame: the scan does entity lookups and line-of-sight tests, and the renderer
        // re-projects the result every frame.
        SmartTargetingClient.clientTick((Minecraft) (Object) this);
    }

    /**
     * Stops the use button's normal action (eating, placing, opening) while a weapon with a tracker is held, because
     * the tracker uses it to retarget. Other guns keep their right-click.
     */
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void avp_human$cancelUseWhileTracking(CallbackInfo callbackInfo) {
        var minecraft = (Minecraft) (Object) this;

        if (minecraft.player != null && SmartTargeting.hasTracker(minecraft.player.getMainHandItem())) {
            // Aimed at a weapon rack the click goes through, so a smart weapon can be mounted; everywhere else the
            // tracker keeps the use button.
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

            // Controllable presses "use" through this request, never the key, so the tracker is told here.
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
     * Fires the held gun and stops vanilla swinging. {@code attack} is vanilla's resolved attack signal, where input
     * mods like Controllable inject their button; reading the key directly would miss it.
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
