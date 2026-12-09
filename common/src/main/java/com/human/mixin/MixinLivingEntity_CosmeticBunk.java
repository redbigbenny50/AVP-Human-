package com.human.mixin;

import com.human.common.gameplay.cosmetic.CosmeticBunks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lets bunk beds work as beds for players and NPCs. Vanilla answers four bed questions only for a BedBlock, so they are
 * answered here for bunks: {@code checkBedExists}, {@code getBedOrientation}, {@code setPosToBed} (which mattress) and
 * {@code stopSleeping} (stand up in front, not inside). Hooked at method start or end, which NeoForge's patches leave
 * in place; every other bed is untouched.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_CosmeticBunk {

    @Unique
    private Vec3 avp_human$bunkStandUp;

    @Inject(method = "checkBedExists", at = @At("HEAD"), cancellable = true)
    private void avp_human$bunkExists(CallbackInfoReturnable<Boolean> callbackInfo) {
        var self = (LivingEntity) (Object) this;
        var pos = self.getSleepingPos();

        if (pos.isPresent() && CosmeticBunks.isBunkBed(self.level(), pos.get())) {
            callbackInfo.setReturnValue(true);
        }
    }

    @Inject(method = "getBedOrientation", at = @At("HEAD"), cancellable = true)
    private void avp_human$bunkOrientation(CallbackInfoReturnable<Direction> callbackInfo) {
        var self = (LivingEntity) (Object) this;
        var pos = self.getSleepingPos();

        if (pos.isPresent()) {
            var direction = CosmeticBunks.orientation(self.level(), pos.get());

            if (direction != null) {
                callbackInfo.setReturnValue(direction);
            }
        }
    }

    @Inject(method = "setPosToBed", at = @At("TAIL"))
    private void avp_human$bunkHeight(BlockPos pos, CallbackInfo callbackInfo) {
        var self = (LivingEntity) (Object) this;

        if (CosmeticBunks.isBunkBed(self.level(), pos)) {
            self.setPos(self.getX(), CosmeticBunks.lyingHeight(self.level(), pos), self.getZ());
        }
    }

    @Inject(method = "stopSleeping", at = @At("HEAD"))
    private void avp_human$bunkWakeStart(CallbackInfo callbackInfo) {
        var self = (LivingEntity) (Object) this;
        avp_human$bunkStandUp = self.getSleepingPos().map(pos -> CosmeticBunks.standUp(self.level(), pos, self)).orElse(null);
    }

    @Inject(method = "stopSleeping", at = @At("TAIL"))
    private void avp_human$bunkWakeEnd(CallbackInfo callbackInfo) {
        if (avp_human$bunkStandUp != null) {
            var self = (LivingEntity) (Object) this;
            self.setPos(avp_human$bunkStandUp);
            avp_human$bunkStandUp = null;
        }
    }
}
