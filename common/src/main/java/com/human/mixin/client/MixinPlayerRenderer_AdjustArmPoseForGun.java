package com.human.mixin.client;

import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.gun.GunData;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.InteractionHand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerRenderer.class)
public class MixinPlayerRenderer_AdjustArmPoseForGun {

    @Inject(method = "getArmPose", at = @At(value = "TAIL"), cancellable = true)
    private static void tryItemPose(AbstractClientPlayer player, InteractionHand hand, CallbackInfoReturnable<HumanoidModel.ArmPose> ci) {
        var itemstack = player.getItemInHand(hand);

        if (!(itemstack.getItem() instanceof GunItem gunItem)) {
            return;
        }

        // Heavy two-handed weapons are always shouldered while held. Other guns still need a reason to come up (aiming
        // or firing, below), or a pistol would be permanently levelled.
        var isHeavyWeapon = gunItem.getGunConfig() == GunData.OLD_PAINLESS
            || gunItem.getGunConfig() == GunData.FLAMETHROWER_SEVASTOPOL
            || gunItem.getGunConfig() == GunData.CHEM_THROWER
            || gunItem.getGunConfig() == GunData.M56_SMARTGUN;

        if (isHeavyWeapon) {
            ci.setReturnValue(HumanoidModel.ArmPose.BOW_AND_ARROW);
            return;
        }

        // isUsingItem() means aiming (right-click); firing uses the attack button. IS_FIRING is set on the stack and
        // synced, so third-person observers see the arms come up while shooting too.
        var isAiming = player.isUsingItem() && player.getUsedItemHand() == hand;
        var isFiring = itemstack.getOrDefault(HumanDataComponents.IS_FIRING.get(), false)
            && hand == InteractionHand.MAIN_HAND;

        if (!isAiming && !isFiring) {
            return;
        }

        ci.setReturnValue(HumanoidModel.ArmPose.CROSSBOW_HOLD);
    }
}
