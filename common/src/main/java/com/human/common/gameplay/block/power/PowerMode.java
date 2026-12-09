package com.human.common.gameplay.block.power;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * A generator's current band, shown by its light: red underpowered, yellow mid, green max, plus OFF when making nothing
 * (a solar panel at night). A block state, so the renderer reads it for free; it changes at most once per sensing
 * interval.
 */
public enum PowerMode implements StringRepresentable {

    OFF("off"),
    LOW("low"),
    MED("med"),
    MAX("max");

    public static final EnumProperty<PowerMode> PROPERTY = EnumProperty.create("power_mode", PowerMode.class);

    private final String serializedName;

    PowerMode(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public String getSerializedName() {
        return serializedName;
    }
}
