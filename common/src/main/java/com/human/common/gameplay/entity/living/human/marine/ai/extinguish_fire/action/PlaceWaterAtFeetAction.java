package com.human.common.gameplay.entity.living.human.marine.ai.extinguish_fire.action;

import com.human.common.gameplay.entity.living.human.marine.Marine;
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
import org.jetbrains.annotations.NotNull;

public class PlaceWaterAtFeetAction {

    private static final InteractionHand HAND_TO_USE = InteractionHand.MAIN_HAND;

    private static final int INTERACT_RANGE_IN_BLOCKS = 3;

    private static final StateKey.Derived<Option<BlockPos>> WATER_POS_OPTION = StateKey.derived("water_pos_option");

    public static Action.Signal perform(Action.Context<? extends Marine> context) {
        var marine = context.getActor();
        var blackboard = context.getBlackboard(Blackboard.Scope.ACTION);
        var mainhandItemStack = marine.getMainHandItem();
        var isWaterBucketEquipped = mainhandItemStack.is(Items.WATER_BUCKET);

        if (!isWaterBucketEquipped) {
            return Action.Signal.ABORT;
        }

        var currentWaterPosOption = blackboard.getOrDefault(WATER_POS_OPTION, Option.none());

        if (currentWaterPosOption.isNone()) {
            var blockPos = getBestPosForWaterPlacement(marine);

            // Pour it the way a player's bucket does, so the Nether and mod dimensions that refuse water are respected.
            // A refusal is remembered (MarineBucketMemory), but only when the spot was clear: lava or a block that
            // can't take water fails everywhere and must not mark this dimension waterless.
            var spotWasClear = marine.level().getBlockState(blockPos).canBeReplaced()
                && marine.level().getFluidState(blockPos).isEmpty();
            var placed = ((net.minecraft.world.item.BucketItem) Items.WATER_BUCKET)
                .emptyContents(null, marine.level(), blockPos, null);

            if (!placed || !marine.level().getBlockState(blockPos).is(Blocks.WATER)) {
                if (spotWasClear) {
                    com.human.common.gameplay.entity.living.human.marine.MarineBucketMemory.markWaterless(marine.level());
                }

                return Action.Signal.ABORT;
            }

            currentWaterPosOption = Option.some(blockPos);
            blackboard.set(WATER_POS_OPTION, currentWaterPosOption);
            marine.setItemInHand(HAND_TO_USE, new ItemStack(Items.BUCKET));
            // And if the water went down but the marine is still burning in two seconds, that is remembered too.
            marine.noteBucketAttempt();
        }

        // Keep the marine told about the water each tick, so if this action is dropped without its finish callback
        // the marine takes the water back itself (Marine.tick).
        blackboard.getOrDefault(WATER_POS_OPTION, Option.none()).ifSome(marine::trackPlacedWater);

        return Action.Signal.CONTINUE;
    }

    private static @NotNull BlockPos getBestPosForWaterPlacement(Marine marine) {
        return BlockPos.betweenClosedStream(marine.getBoundingBox())
            .filter(blockPos -> com.human.common.util.HumanFire.isFire(marine.level().getBlockState(blockPos)))
            .findFirst()
            .orElse(marine.blockPosition());
    }

    public static void onFinish(Action.Context<? extends Marine> context) {
        var marine = context.getActor();
        var blackboard = context.getBlackboard(Blackboard.Scope.ACTION);
        var waterPosOption = blackboard.getOrDefault(WATER_POS_OPTION, Option.none());

        waterPosOption.ifSome(blockPos -> {
            var blockState = marine.level().getBlockState(blockPos);

            if (
                blockState.is(Blocks.WATER)
                    && marine.distanceToSqr(blockPos.getCenter()) <= INTERACT_RANGE_IN_BLOCKS * INTERACT_RANGE_IN_BLOCKS
            ) {
                // Water there and the marine is close enough: pick it back up.
                marine.level().setBlock(blockPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                // Add the water bucket back to the marine's inventory.
                marine.keepOrDrop(new ItemStack(Items.WATER_BUCKET)); // dropped if it no longer fits
            } else {
                // Otherwise the water is gone or out of reach: return an empty bucket.
                marine.keepOrDrop(new ItemStack(Items.BUCKET)); // dropped if it no longer fits
            }

            marine.setItemInHand(HAND_TO_USE, ItemStack.EMPTY);
            marine.clearPlacedWater();
        });
    }

    private PlaceWaterAtFeetAction() {
        throw new UnsupportedOperationException();
    }
}
