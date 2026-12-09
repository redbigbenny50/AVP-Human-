package com.human.common.gameplay.machine;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * What a machine's front shows: OFF (default, LED dark), ON (has power, green LED), WORKING (processing,
 * animates).
 */
public enum MachineState implements StringRepresentable {

    OFF("off"),

    ON("on"),

    WORKING("working");

    private final String name;

    MachineState(String name) {
        this.name = name;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name;
    }
}
