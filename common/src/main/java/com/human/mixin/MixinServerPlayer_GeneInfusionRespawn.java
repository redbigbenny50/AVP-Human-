package com.human.mixin;

import com.human.common.gameplay.gene.infusion.PlayerGeneInfusion;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A player respawns with their gene infusion still active. Vanilla's {@code restoreFrom} copies neither effects nor the
 * gene manager, so the infusion and its remaining time are copied here, after it. Covers death and the End return.
 */
@Mixin(ServerPlayer.class)
public abstract class MixinServerPlayer_GeneInfusionRespawn {

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void avp_human$keepGeneInfusion(ServerPlayer oldPlayer, boolean keepEverything, CallbackInfo callback) {
        PlayerGeneInfusion.carryOver(oldPlayer, (ServerPlayer) (Object) this);
    }
}
