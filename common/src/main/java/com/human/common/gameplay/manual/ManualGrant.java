package com.human.common.gameplay.manual;

import com.human.common.registry.init.HumanManuals;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Hands every player one copy of each join-granted volume. Tracked by a player tag per volume rather than "first join",
 * so players who joined before a volume existed get it on their next login and relogs don't duplicate it. A full
 * inventory drops the book at their feet.
 */
public final class ManualGrant {

    private ManualGrant() {}

    public static void grantIfNeeded(ServerPlayer player) {
        if (player == null) {
            return;
        }
        for (ManualVolume volume : ManualVolume.values()) {
            if (!volume.grantedOnJoin || player.getTags().contains(volume.grantTag())) {
                continue;
            }
            var item = HumanManuals.item(volume);
            if (item == null) {
                continue;
            }
            ItemStack book = new ItemStack(item);
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
            player.addTag(volume.grantTag());
        }
    }
}
