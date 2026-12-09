package com.human.common.gameplay.power.upgrade;

/**
 * What can go in a battery's upgrade slots. Colour-coded cards: red redstone, grey armoured, green capacity, purple
 * emergency, blue transfer, white alarm. Stackable upgrades (capacity, transfer) add up across slots; modules (the
 * rest) are installed or not, so a second copy is refused.
 */
public enum BatteryUpgrade {

    CAPACITY("capacity", true),
    TRANSFER("transfer", true),
    EMERGENCY("emergency", false),
    REDSTONE("redstone", false),
    ALARM("alarm", false),
    ARMORED("armored", false);

    private final String id;

    private final boolean stackable;

    BatteryUpgrade(String id, boolean stackable) {
        this.id = id;
        this.stackable = stackable;
    }

    public String id() {
        return id;
    }

    public boolean stackable() {
        return stackable;
    }
}
