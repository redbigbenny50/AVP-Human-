package com.human.common.gameplay.fabrication;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;

/**
 * The four blocks of a fabricator (2 wide, 2 tall, 1 deep). The core holds everything; the others fill the footprint.
 * <p>
 * The extra column is on the core's clockwise side: BLib mirrors cube X on load, so the model's -X extends toward world
 * +X, which BLib's block rotation carries to the facing's clockwise side.
 */
public enum FabricatorPart implements StringRepresentable {

    CORE("core", false, false),
    SIDE("side", true, false),
    TOP("top", false, true),
    TOP_SIDE("top_side", true, true);

    private final String name;

    private final boolean side;

    private final boolean top;

    FabricatorPart(String name, boolean side, boolean top) {
        this.name = name;
        this.side = side;
        this.top = top;
    }

    @Override
    public @NotNull String getSerializedName() {
        return name;
    }

    /** Where this part sits, given the core's position and facing. */
    public BlockPos fromCore(BlockPos core, Direction facing) {
        var pos = core;

        if (side) {
            pos = pos.relative(facing.getClockWise());
        }

        if (top) {
            pos = pos.above();
        }

        return pos;
    }

    /** The core's position, given this part's position and facing. */
    public BlockPos toCore(BlockPos pos, Direction facing) {
        var core = pos;

        if (side) {
            core = core.relative(facing.getCounterClockWise());
        }

        if (top) {
            core = core.below();
        }

        return core;
    }
}
