package com.human.common.gameplay.workstation;

import com.human.common.registry.init.item.HumanItems;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * The Machinist's Workbench lists, worked like the electronics workstation ({@link ElectronicsCrafting}). It makes
 * {@code #avp_human:machinist} (base machines and upgrade cards), crafting {@code #avp_human:machinist_parts} on the
 * way when storage lacks them; everything else must already be in storage. Cards are grouped: machine, then battery and
 * charging hub, then sentry.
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
