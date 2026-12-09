package com.human.mixin.client;

import com.human.common.gameplay.item.GunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Shows the gun cooldown overlay only on the slot holding the gun being fired. Cooldowns are per item, so only
 * {@code GuiGraphics.renderItemDecorations} (the only caller of {@code getCooldownPercent}) knows which stack it draws.
 * The test is reference identity with {@code getMainHandItem()}, so another stack of the same gun never matches. Only
 * guns are affected; ender pearls and shields keep vanilla behaviour.
 */
@Mixin(GuiGraphics.class)
public class MixinGuiGraphics_GunCooldownOverlayOnHeldSlotOnly {

    @Redirect(
        method = "renderItemDecorations(Lnet/minecraft/client/gui/Font;Lnet/minecraft/world/item/ItemStack;IILjava/lang/String;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemCooldowns;getCooldownPercent(Lnet/minecraft/world/item/Item;F)F"
        )
    )
    private float avp_human$onlyOnHeldSlot(
        ItemCooldowns cooldowns,
        Item item,
        float partialTick,
        // The target method's own parameters, appended: a @Redirect handler may declare them after the redirected
        // call's,
        // which is the only way to reach the ItemStack being decorated.
        Font font,
        ItemStack itemStack,
        int x,
        int y,
        String text
    ) {
        if (item instanceof GunItem) {
            var player = Minecraft.getInstance().player;

            if (player != null && itemStack != player.getMainHandItem()) {
                return 0.0F;
            }
        }

        return cooldowns.getCooldownPercent(item, partialTick);
    }
}
