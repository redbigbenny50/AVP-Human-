package com.human.common.gameplay.manual;

import com.human.common.registry.init.HumanManuals;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Hands every player one copy of each join-granted volume ([stated] Nov 11: "when they spawn in the first time since
 * its added all players should get one after adding this update").
 * <p>
 * Tracked by a player tag per volume, not by "first join": a player who was already in the world before this update has
 * no tag, so they get the book on their next login, and the tag then stops a relog producing another. A full inventory
 * drops the book at their feet rather than losing it, the same as avp_alien's field manual.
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
