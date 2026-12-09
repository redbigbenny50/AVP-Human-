package com.human.common.gameplay.block;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.BeaconBeamBlock;
import net.minecraft.world.level.block.SlabBlock;
import org.jetbrains.annotations.NotNull;

/**
 * A slab of coloured industrial glass that tints a beacon beam. Vanilla has no stained slab, and
 * {@link BeaconBeamBlock} is what makes a beacon take a block's colour, so without it the beam would shine white
 * through these.
 */
public class StainedIndustrialGlassSlabBlock extends SlabBlock implements BeaconBeamBlock {

    private final DyeColor dyeColor;

    public StainedIndustrialGlassSlabBlock(DyeColor dyeColor, Properties properties) {
        super(properties);

        this.dyeColor = dyeColor;
    }

    @Override
    public @NotNull DyeColor getColor() {
        return dyeColor;
    }
}
