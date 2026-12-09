package com.human.common.gameplay.item;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/**
 * Places the wheel by its blades rather than its hub. Collision is one cube at the hub and the blades are render-only,
 * so the hub is lifted a block: on ground the bottom blade sits at ground level, and on water the hub sits above the
 * surface with the blades in it, which also keeps water from pouring over the top.
 */
public class HydroelectricGeneratorBlockItem extends BlockItem {

    public HydroelectricGeneratorBlockItem() {
        super(com.human.common.registry.init.HumanBlocks.HYDROELECTRIC_GENERATOR.get(), new Properties());
    }

    /**
     * Returning null refuses the placement, so every early-out returns the untouched context instead (vanilla
     * behaviour).
     */
    @Override
    public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        var level = context.getLevel();
        var clicked = context.getClickedPos();

        // Placed against another wheel section, match its hub instead of lifting, so the two join as one run.
        var against = context.getClickedFace().getOpposite();
        var neighbour = clicked.relative(against);

        if (level.getBlockState(neighbour).getBlock() == getBlock()) {
            // Sit at the neighbour's own level: same hub height, so the sections form one wheel.
            return BlockPlaceContext.at(context, neighbour.relative(context.getClickedFace()), context.getClickedFace());
        }

        // Clicking a water surface: the hub goes ABOVE the water, blades below it.
        if (isWater(level.getFluidState(clicked).getType())) {
            return lift(context, clicked.above());
        }

        // Clicking solid ground: one more block up, so the lower blades clear the ground instead of sinking into it.
        return lift(context, clicked.above());
    }

    private static boolean isWater(net.minecraft.world.level.material.Fluid fluid) {
        return fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER;
    }

    /** Moves the placement to {@code target} only when that space can actually take the block. */
    private static BlockPlaceContext lift(BlockPlaceContext context, BlockPos target) {
        var level = context.getLevel();
        var state = level.getBlockState(target);

        // Never lift into something solid: better to place where the player clicked than to refuse or overwrite.
        if (!state.canBeReplaced(context)) {
            return context;
        }

        return BlockPlaceContext.at(context, target, context.getClickedFace());
    }
}
