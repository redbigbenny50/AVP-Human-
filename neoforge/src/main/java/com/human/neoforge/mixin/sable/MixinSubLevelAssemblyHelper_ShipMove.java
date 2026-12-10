package com.human.neoforge.mixin.sable;

import com.human.common.gameplay.ship.ShipMoves;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Create Aeronautics ships: Sable moves every block of a ship (building it and landing it) through
 * {@code SubLevelAssemblyHelper.moveBlocks}. This wraps that call with {@link ShipMoves#begin} and
 * {@link ShipMoves#finish}, so moved fuse panels, cryotanks, pipes and cables keep their links and face settings.
 * Applied only with Sable installed ({@code SableMixinPlugin}). Wrapping the whole call (rather than a HEAD and a
 * RETURN inject sharing a static stack) means each move keeps its own batch, and a move that throws can no longer leave
 * its batch, and the level it holds, stuck in memory for the rest of the session.
 */
@Mixin(targets = "dev.ryanhcode.sable.api.SubLevelAssemblyHelper", remap = false)
public abstract class MixinSubLevelAssemblyHelper_ShipMove {

    @WrapMethod(method = "moveBlocks", remap = false)
    private static void avp_human$wrapShipMove(
        ServerLevel level,
        SubLevelAssemblyHelper.AssemblyTransform transform,
        Iterable<BlockPos> blocks,
        Operation<Void> original
    ) {
        var batch = ShipMoves.begin(level, blocks);

        original.call(level, transform, blocks);

        // Only after a move that finished: a move that threw has no reliable new positions to restore links at, so
        // its batch is simply dropped (as the old RETURN inject never ran either).
        ShipMoves.finish(batch, transform.getLevel(), transform.getRotation(), transform::apply);
    }
}
