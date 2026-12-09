package com.human.common.gameplay.power;

import org.jetbrains.annotations.Nullable;

/**
 * What a battery is for: primary, reserve (kicks in once primaries are empty) or storage only. Saved as a string, never
 * an ordinal: {@link #byName} falls back to {@link #PRIMARY} for anything unknown, so a pasted, corrupt or future tag
 * can't crash the chunk load.
 */
public enum StoreMode {

    /** Discharges whenever the grid is short. */
    PRIMARY("primary", PowerNode.STORE_PRIMARY),

    /** Holds its charge until every primary is empty or cut off. */
    RESERVE("reserve", PowerNode.STORE_RESERVE),

    /** A pure sink: charges, never gives power back. */
    STORAGE_ONLY("storage_only", PowerNode.STORE_NEVER_DISCHARGES);

    private final String id;

    private final int priority;

    StoreMode(String id, int priority) {
        this.id = id;
        this.priority = priority;
    }

    public String id() {
        return id;
    }

    public int priority() {
        return priority;
    }

    public StoreMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** Never throws. An unknown, empty or absent name is PRIMARY. */
    public static StoreMode byName(@Nullable String name) {
        if (name != null) {
            for (var mode : values()) {
                if (mode.id.equals(name)) {
                    return mode;
                }
            }
        }

        return PRIMARY;
    }
}
