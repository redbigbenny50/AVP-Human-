package com.human.common.gameplay.item.gun;

import com.human.common.registry.init.item.HumanItems;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Classifies a gun's ammunition into a caliber, for armour rules that care what hit them. Derived from the ammunition
 * item, so guns added later are classified automatically. The names are the wire format shared with avp_alien's
 * {@code BulletResistance}, so they are constants that must change in both places together.
 */
public final class GunCalibers {

    public static final String SMALL = "small";

    public static final String MEDIUM = "medium";

    public static final String HEAVY = "heavy";

    public static final String CASELESS = "caseless";

    public static final String SHELL = "shell";

    /** Rockets and fuel - not "bullets" for an armour rule. The drums classify by the round they feed. */
    public static final String OTHER = "other";

    private GunCalibers() {}

    public static String of(@Nullable GunConfig gunConfig) {
        if (gunConfig == null || gunConfig.ammunitionItemSupplier() == null) {
            return OTHER;
        }

        return of(gunConfig.ammunitionItemSupplier().get().asItem());
    }

    public static String of(Item ammunitionItem) {
        if (ammunitionItem == HumanItems.SMALL_BULLET.get()) {
            return SMALL;
        }
        if (ammunitionItem == HumanItems.MEDIUM_BULLET.get()) {
            return MEDIUM;
        }
        if (ammunitionItem == HumanItems.HEAVY_BULLET.get()) {
            return HEAVY;
        }
        if (ammunitionItem == HumanItems.CASELESS_BULLET.get()) {
            return CASELESS;
        }
        if (ammunitionItem == HumanItems.SHOTGUN_SHELL.get()) {
            return SHELL;
        }

        // Drums classify by the round they feed: the smartgun fires caseless and Old Painless a medium round. Classed
        // by item alone, both would fall under OTHER and skip every armour rule.
        if (ammunitionItem == HumanItems.DRUM_CARTRIDGE.get()) {
            return CASELESS;
        }
        if (ammunitionItem == HumanItems.DRUM_CANNISTER.get()) {
            return MEDIUM;
        }

        return OTHER;
    }
}
