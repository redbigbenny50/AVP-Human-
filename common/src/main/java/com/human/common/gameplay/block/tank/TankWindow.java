package com.human.common.gameplay.block.tank;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Which part of the centred window a block carries on the faces along one axis. FULL is the middle block on odd
 * widths; on even widths LOW and HIGH are the halves either side of the middle seam. NONE elsewhere, or when
 * windows are off.
 */
public enum TankWindow implements StringRepresentable {

    NONE("none"),
    FULL("full"),
    LOW("low"),
    HIGH("high");

    private final String serializedName;

    TankWindow(String serializedName) {
        this.serializedName = serializedName;
    }

    @Override
    public @NotNull String getSerializedName() {
        return serializedName;
    }
}
