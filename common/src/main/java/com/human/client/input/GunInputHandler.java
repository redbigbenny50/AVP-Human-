package com.human.client.input;

import com.human.Human;
import com.human.common.gameplay.item.GunItem;
import com.human.common.network.packet.C2SGunFirePayload;
import net.minecraft.client.Minecraft;

public class GunInputHandler {

    private static int firingTicks;

    private static boolean wasFiring;

    /**
     * Drives gun fire from vanilla's resolved attack flag, the value {@code handleKeybinds} passes to
     * {@code continueAttack}. Don't read {@code keyAttack.isDown()}: controller mods such as Controllable inject their
     * attack input into that expression only, so the raw key never sees it.
     */
    public static void tick(Minecraft minecraft, boolean attackDown) {
        if (!attackDown || !isTryingToFireGun(minecraft)) {
            reset();
            return;
        }

        var player = minecraft.player;
        var itemStack = player.getMainHandItem();
        var tickProgress = wasFiring ? firingTicks : 0;

        wasFiring = true;
        firingTicks++;

        if (itemStack.getItem() instanceof GunItem gunItem) {
            // An empty chem thrower with more than one vapor carried: the trigger only says to use the reload key, so
            // the wheel never pops up unasked. With one kind, the server loads it on the trigger. Done here because
            // the fire pipeline runs on the server only.
            if (
                com.human.common.gameplay.item.gun.chem.ChemThrowerReloading.isChemThrower(itemStack)
                    && itemStack.getOrDefault(com.human.common.registry.init.HumanDataComponents.AMMUNITION.get(), 0) <= 0
            ) {
                com.human.common.gameplay.item.gun.chem.ChemThrowerReloading.onEmptyClient(player, itemStack);
            }

            // The server owns shots, hit detection, ammunition and confirmed recoil.
            Human.MOD.networking().sendToServer(new C2SGunFirePayload(tickProgress, player.getYRot(), player.getXRot()));
        }
    }

    public static boolean isHoldingGun(Minecraft minecraft) {
        return minecraft.player != null && minecraft.player.getMainHandItem().getItem() instanceof GunItem;
    }

    /**
     * Everything about firing except the attack signal. The screen and mouse-grabbed tests repeat vanilla's own as a
     * cheap guard for other callers.
     */
    private static boolean isTryingToFireGun(Minecraft minecraft) {
        // A spectator keeps the gun it was holding, but cannot fire it.
        return minecraft.screen == null
            && minecraft.player != null
            && !minecraft.player.isSpectator()
            && minecraft.mouseHandler.isMouseGrabbed()
            && isHoldingGun(minecraft);
    }

    private static void reset() {
        firingTicks = 0;
        wasFiring = false;
    }

    private GunInputHandler() {
        throw new UnsupportedOperationException();
    }
}
