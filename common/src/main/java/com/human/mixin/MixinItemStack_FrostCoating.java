package com.human.mixin;

import com.human.common.gameplay.cryotech.FrostCoating;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * [stated] Dec 2 - a Frost Coated weapon shows "Frost Coating: 84/100" under its name, and what it does. A mixin
 * because the coating goes on other mods' weapons too - the same arrangement as avp_predator's sharpened edge.
 */
@Mixin(ItemStack.class)
public abstract class MixinItemStack_FrostCoating {

    @Inject(method = "getTooltipLines", at = @At("RETURN"))
    private void avp_human$frostCoatingTooltip(
        Item.TooltipContext context,
        Player player,
        TooltipFlag flag,
        CallbackInfoReturnable<List<Component>> cir
    ) {
        var extra = FrostCoating.tooltip((ItemStack) (Object) this);

        if (extra.isEmpty()) {
            return;
        }

        var lines = cir.getReturnValue();

        try {
            lines.addAll(Math.min(1, lines.size()), extra);
        } catch (UnsupportedOperationException ignored) {
            // A hidden tooltip returns an immutable empty list: nothing is shown, so nothing to add.
        }
    }
}
