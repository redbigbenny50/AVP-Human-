package com.human.common.gameplay.entity.living.human.marine.ai.break_fall.action;

import com.human.common.gameplay.entity.living.human.marine.Marine;
import com.human.common.gameplay.entity.living.human.marine.ai.break_fall.BreakFallSensors;
import com.just.ai.goap.StateKey;
import com.just.ai.goap.action.Action;
import com.just.ai.goap.state.Blackboard;
import com.just.core.functional.option.Option;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

public class PlaceWaterToBreakFallAction {

    private static final InteractionHand HAND_TO_USE = InteractionHand.MAIN_HAND;

    private static final int INTERACT_RANGE_IN_BLOCKS = 3;

    private static final StateKey.Derived<Option<BlockPos>> KEY_WATER_POS_OPTION = StateKey.derived("water_pos_option");

    public static Action.Signal perform(Action.Context<? extends Marine> context) {
        var marine = context.getActor();
        var worldState = context.getWorldState();

        var blackboard = context.getBlackboard(Blackboard.Scope.ACTION);
        var currentWaterPosOption = blackboard.getOrDefault(KEY_WATER_POS_OPTION, Option.none());

        if (currentWaterPosOption.isNone()) {

            var landingPosOption = worldState.getOrDefault(
                BreakFallSensors.LANDING_BLOCK_POS.key(),
                Option.none()
            );

            if (landingPosOption.isNone()) {
                return Action.Signal.ABORT;
            }

            var landingPos = landingPosOption.unwrap();
            var level = marine.level();

            // The landing block may have changed since planning.
            var landingState = level.getBlockState(landingPos);

            if (!landingState.canBeReplaced()) {
                return Action.Signal.ABORT;
            }

            level.setBlock(landingPos, Blocks.WATER.defaultBlockState(), Block.UPDATE_ALL);
            currentWaterPosOption = Option.some(landingPos);
            blackboard.set(KEY_WATER_POS_OPTION, currentWaterPosOption);
            marine.setItemInHand(HAND_TO_USE, new ItemStack(Items.BUCKET));

        }

        // Keep the marine told about the water each tick, so if this action is dropped without its finish callback the
        // marine takes the water back itself (Marine.tick).
        blackboard.getOrDefault(KEY_WATER_POS_OPTION, Option.none()).ifSome(marine::trackPlacedWater);

        return Action.Signal.CONTINUE;
    }

    public static void onFinish(Action.Context<? extends Marine> context) {
        var marine = context.getActor();
        var blackboard = context.getBlackboard(Blackboard.Scope.ACTION);
        var waterPosOption = blackboard.getOrDefault(KEY_WATER_POS_OPTION, Option.none());

        waterPosOption.ifSome(blockPos -> {
            var blockState = marine.level().getBlockState(blockPos);

            if (
                blockState.is(Blocks.WATER)
                    && marine.distanceToSqr(blockPos.getCenter()) <= INTERACT_RANGE_IN_BLOCKS * INTERACT_RANGE_IN_BLOCKS
            ) {
                // Water, and close enough to scoop it back up.
                marine.level().setBlock(blockPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                marine.keepOrDrop(new ItemStack(Items.WATER_BUCKET)); // dropped if it no longer fits
            } else {
                // Gone or out of reach: return just the empty bucket.
                marine.keepOrDrop(new ItemStack(Items.BUCKET)); // dropped if it no longer fits
            }

            marine.setItemInHand(HAND_TO_USE, ItemStack.EMPTY);
            marine.clearPlacedWater();
        });
    }

    private PlaceWaterToBreakFallAction() {
        throw new UnsupportedOperationException();
    }
}
