package com.human.neoforge.mixin.sable;

import com.human.common.gameplay.ship.ShipMoves;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Create Aeronautics ships: Sable moves every block of a ship (building it and landing it) through
 * {@code SubLevelAssemblyHelper.moveBlocks}. This wraps that call with {@link ShipMoves#begin} and
 * {@link ShipMoves#finish}, so moved fuse panels, cryotanks, pipes and cables keep their links and face settings.
 * Applied only with Sable installed ({@code SableMixinPlugin}); a stack, not a field, in case one move starts another.
 */
@Mixin(targets = "dev.ryanhcode.sable.api.SubLevelAssemblyHelper", remap = false)
public abstract class MixinSubLevelAssemblyHelper_ShipMove {

    @Unique
    private static final Deque<ShipMoves.Batch> avp_human$batches = new ArrayDeque<>();

    @Inject(method = "moveBlocks", at = @At("HEAD"), remap = false)
    private static void avp_human$beginShipMove(
        ServerLevel level,
        SubLevelAssemblyHelper.AssemblyTransform transform,
        Iterable<BlockPos> blocks,
        CallbackInfo callbackInfo
    ) {
        avp_human$batches.push(ShipMoves.begin(level, blocks));
    }

    @Inject(method = "moveBlocks", at = @At("RETURN"), remap = false)
    private static void avp_human$finishShipMove(
        ServerLevel level,
        SubLevelAssemblyHelper.AssemblyTransform transform,
        Iterable<BlockPos> blocks,
        CallbackInfo callbackInfo
    ) {
        var batch = avp_human$batches.poll();

        if (batch != null) {
            ShipMoves.finish(batch, transform.getLevel(), transform.getRotation(), transform::apply);
        }
    }
}
