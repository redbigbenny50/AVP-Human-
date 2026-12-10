package com.human.mixin;

import com.human.common.gameplay.item.ArmorCaseItem;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ArmorStand.class)
public abstract class MixinArmorStand_EquipArmorFromArmorCase {

    @org.spongepowered.asm.mixin.Shadow
    private boolean isDisabled(net.minecraft.world.entity.EquipmentSlot slot) {
        throw new AssertionError();
    }

    @Inject(at = @At("HEAD"), method = "interactAt", cancellable = true)
    public void interactAt(
        Player player,
        Vec3 vec3,
        InteractionHand interactionHand,
        CallbackInfoReturnable<InteractionResult> callbackInfo
    ) {
        var itemStack = player.getItemInHand(interactionHand);

        // A marker stand, or a spectator, gets vanilla's handling (nothing happens); locked slots are left alone.
        if (!player.level().isClientSide && itemStack.is(HumanItems.ARMOR_CASE.get())) {
            var armorStand = ArmorStand.class.cast(this);

            if (armorStand.isMarker() || player.isSpectator()) {
                return;
            }

            ArmorCaseItem.swapArmorSlots(armorStand, itemStack, this::isDisabled);
            callbackInfo.setReturnValue(InteractionResult.SUCCESS);
        }
    }
}
