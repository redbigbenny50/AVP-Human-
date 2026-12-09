package com.human.common.gameplay.cosmetic;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * Where a wall piece is mounted: any of the six faces. Pieces are modelled flush against the wall behind them; on the
 * floor they lie face-up, on the ceiling face-down, and FACING sets their turn. The model turns about X first (floor
 * +90, ceiling -90, i.e. blockstate x 270 / 90), then by its facing.
 */
public enum CosmeticMount implements StringRepresentable {

    WALL("wall"),
    FLOOR("floor"),
    CEILING("ceiling");

    private final String id;

    CosmeticMount(String id) {
        this.id = id;
    }

    @Override
    public @NotNull String getSerializedName() {
        return id;
    }
}
