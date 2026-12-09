package com.human.common.gameplay.distributor;

/**
 * When a distributor pours: ALWAYS while it has vapor and power, REDSTONE only while redstone-powered, SENSOR while a
 * hostile mob is inside its room and for a few seconds after it clears. A MUTHUR remote command
 * ({@link DistributorRemote}) overrides whichever is set.
 */
public enum DistributorMode {

    ALWAYS("always"),
    REDSTONE("redstone"),
    SENSOR("sensor");

    private static final DistributorMode[] VALUES = values();

    private final String id;

    DistributorMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return "gui.avp_human.distributor.mode." + id;
    }

    public static DistributorMode byOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < VALUES.length ? VALUES[ordinal] : ALWAYS;
    }

    public static DistributorMode byId(String id) {
        for (var mode : VALUES) {
            if (mode.id.equals(id)) {
                return mode;
            }
        }

        return ALWAYS;
    }
}
