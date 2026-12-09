package com.human.common.gameplay.cryotech;

import com.human.common.registry.init.item.HumanItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The Cryo Station's three tabs, each with what goes in its two slots, what comes out and how long it takes. Read by
 * the station's menu and screen and by the recipe viewers, so they never disagree: Cryofluid (a powder snow bucket, or
 * a water bucket plus Cryogel), Cryogel (from slime balls), and Frost Coating (a melee weapon plus Cryogel, for
 * {@link FrostCoating#HITS} hits).
 */
public enum CryoStationJob {

    CRYOFLUID("cryofluid", 100, true),
    CRYOGEL("cryogel", 60, false),
    FROST_COATING("frost_coating", 100, true);

    private final String id;

    private final int ticks;

    private final boolean bottomUsed;

    CryoStationJob(String id, int ticks, boolean bottomUsed) {
        this.id = id;
        this.ticks = ticks;
        this.bottomUsed = bottomUsed;
    }

    /** Lang keys use this: {@code gui.avp_human.cryo_station.tab.<id>}. */
    public String id() {
        return id;
    }

    /** How long one job takes, ticks. */
    public int ticks() {
        return ticks;
    }

    /** Whether the bottom slot is used on this tab at all (the Cryogel tab has none). */
    public boolean bottomUsed() {
        return bottomUsed;
    }

    public static CryoStationJob byIndex(int index) {
        var values = values();
        return values[Math.floorMod(index, values.length)];
    }

    /** {@return whether this may go in the TOP slot on this tab} */
    public boolean topAccepts(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        return switch (this) {
            case CRYOFLUID -> stack.is(Items.POWDER_SNOW_BUCKET) || stack.is(Items.WATER_BUCKET);
            case CRYOGEL -> stack.is(Items.SLIME_BALL);
            case FROST_COATING -> FrostCoating.canCoat(stack);
        };
    }

    /** {@return whether this may go in the BOTTOM slot on this tab} Only ever Cryogel. */
    public boolean bottomAccepts(ItemStack stack) {
        return bottomUsed && !stack.isEmpty() && stack.is(HumanItems.CRYOGEL.get());
    }

    /** {@return whether the bottom slot's Cryogel is needed for this top item} Water needs it; powder snow does not. */
    public boolean needsGel(ItemStack top) {
        return switch (this) {
            case CRYOFLUID -> top.is(Items.WATER_BUCKET);
            case CRYOGEL -> false;
            case FROST_COATING -> true;
        };
    }

    /** {@return what one job makes from these, or EMPTY if they make nothing} */
    public ItemStack result(ItemStack top, ItemStack bottom) {
        if (!topAccepts(top)) {
            return ItemStack.EMPTY;
        }

        if (needsGel(top) && !bottomAccepts(bottom)) {
            return ItemStack.EMPTY;
        }

        return switch (this) {
            case CRYOFLUID -> new ItemStack(HumanItems.CRYOFLUID_BUCKET.get());
            case CRYOGEL -> new ItemStack(HumanItems.CRYOGEL.get());
            case FROST_COATING -> FrostCoating.coat(top);
        };
    }
}
