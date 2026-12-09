package com.human.mixin.client;

import com.human.client.effect.NukedFoliageTint;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Blends every leaf toward the fallout foliage colour inside the nuked biome. Wraps the lookup's result rather than
 * re-registering handlers, so any {@link LeavesBlock}, third-party trees included, is covered whatever its handler.
 * Only models with a {@code tintindex} can be tinted; the mod ships overrides putting azalea leaves on
 * {@code block/leaves} for that.
 */
@Mixin(net.minecraft.client.color.block.BlockColors.class)
public class MixinBlockColors_NukedFoliage {

    @Inject(
        method = "getColor(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;I)I",
        at = @At("RETURN"),
        cancellable = true
    )
    private void avp_human$blendLeavesTowardFallout(
        BlockState state,
        BlockAndTintGetter level,
        BlockPos pos,
        int tintIndex,
        CallbackInfoReturnable<Integer> callbackInfo
    ) {
        // level and pos are nullable on this path - the item/inventory lookups pass neither.
        if (level == null || pos == null || !(state.getBlock() instanceof LeavesBlock)) {
            return;
        }

        var original = callbackInfo.getReturnValueI();
        var tinted = NukedFoliageTint.applyTo(original, level, pos);

        if (tinted != original) {
            callbackInfo.setReturnValue(tinted);
        }
    }
}
