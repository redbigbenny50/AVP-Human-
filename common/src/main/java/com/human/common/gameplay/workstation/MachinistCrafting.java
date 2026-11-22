package com.human.common.gameplay.workstation;

import com.human.common.registry.init.item.HumanItems;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * The Machinist's Workbench's lists. [stated] Nov 16 - it works the same way as the electronics workstation (see
 * {@link ElectronicsCrafting}): pick a machine or an upgrade card, and it is built from what its storage holds.
 * <ul>
 * <li>It makes {@code #avp_human:machinist} - the base edition of each machine, and the upgrade cards.</li>
 * <li>On the way it crafts {@code #avp_human:machinist_parts} when storage lacks them: vanilla furnaces, pistons,
 * buckets and the like, nuggets and storage blocks from ingots.</li>
 * <li>Everything else - machine blocks, desk terminals, electronics, tanks, canisters, smelted materials - must already
 * be in its storage.</li>
 * </ul>
 * Machines are listed by id, as in the approved mock. [stated] Nov 16 - the cards are grouped: machine cards, then
 * battery and charging hub cards, then sentry cards.
 */
public final class MachinistCrafting {

    public static final ElectronicsCrafting.Bench BENCH = new ElectronicsCrafting.Bench(
        HumanItemTags.MACHINIST,
        HumanItemTags.MACHINIST_PARTS,
        MachinistCrafting::order
    );

    private MachinistCrafting() {}

    private static List<Item> order() {
        return List.of(
            // Machine cards.
            HumanItems.SPEED_UPGRADE.get(),
            HumanItems.EFFICIENCY_UPGRADE.get(),
            HumanItems.HUB_UPGRADE.get(),
            HumanItems.REDSTONE_UPGRADE.get(),
            // Battery and charging hub cards.
            HumanItems.CAPACITY_UPGRADE.get(),
            HumanItems.TRANSFER_UPGRADE.get(),
            HumanItems.EMERGENCY_UPGRADE.get(),
            HumanItems.ALARM_UPGRADE.get(),
            HumanItems.ARMORED_UPGRADE.get(),
            // Sentry cards.
            HumanItems.RANGE_UPGRADE.get(),
            HumanItems.WIDE_CONE_UPGRADE.get(),
            HumanItems.COOLING_UPGRADE.get(),
            HumanItems.DEFENSE_UPGRADE.get(),
            HumanItems.CASELESS_AMMO_UPGRADE.get(),
            HumanItems.ROCKET_AMMO_UPGRADE.get()
        );
    }
}
