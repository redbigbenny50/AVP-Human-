package com.human.mixin.client;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.common.gameplay.item.GunItem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class MixinGui_CrosshairPickEntityWithinGunRange {

    @org.spongepowered.asm.mixin.Unique
    private static long avp_human$pickedAt = Long.MIN_VALUE;

    @org.spongepowered.asm.mixin.Unique
    private static net.minecraft.world.entity.player.@org.jetbrains.annotations.Nullable Player avp_human$pickedBy;

    @org.spongepowered.asm.mixin.Unique
    private static net.minecraft.world.entity.@org.jetbrains.annotations.Nullable Entity avp_human$picked;

    @Inject(method = "renderCrosshair", at = @At("HEAD"))
    private void modifyAttackIndicator(GuiGraphics guiGraphics, DeltaTracker deltaTracker, CallbackInfo ci) {
        var client = Minecraft.getInstance();
        var player = client.player;

        if (player == null) {
            return;
        }

        var itemStack = player.getMainHandItem();

        if (!(itemStack.getItem() instanceof GunItem gun)) {
            return;
        }

        // Dec 1 - once a GAME TICK, not once a frame. The search runs the whole gun range (up to 128 blocks) through
        // every entity along it; at 60+ frames a second that was dozens of long entity searches a second while merely
        // holding a gun. What it picks only matters at tick rate, so the pick is kept and re-applied between ticks.
        var gameTime = player.level().getGameTime();

        if (gameTime != avp_human$pickedAt || player != avp_human$pickedBy) {
            avp_human$pickedAt = gameTime;
            avp_human$pickedBy = player;
            var hitResult = ProjectileUtil.getHitResultOnViewVector(
                player,
                entity -> entity.getType() == EntityType.END_CRYSTAL || BLibEntityPredicates.isAlive(entity),
                gun.getGunConfig().getDefaultFireMode().range()
            );
            avp_human$picked = hitResult instanceof EntityHitResult entityHitResult
                ? entityHitResult.getEntity()
                : null;
        }

        if (avp_human$picked != null && !avp_human$picked.isRemoved()) {
            client.crosshairPickEntity = avp_human$picked;
        }
    }
}
