package com.human.mixin;

import com.human.common.gameplay.block.entity.power.impl.BatteryBlockEntity;
import com.human.common.gameplay.block.power.BatteryBlock;
import com.human.common.registry.init.HumanBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/**
 * A battery with the armoured upgrade has obsidian blast resistance. Vanilla reads blast resistance from the block, so
 * the answer is raised here at RETURN of {@code ExplosionDamageCalculator.getBlockExplosionResistance}, which every
 * explosion asks per block on both loaders; entity-specific calculators call it through super.
 */
@Mixin(ExplosionDamageCalculator.class)
public abstract class MixinExplosionDamageCalculator_ArmoredBattery {

    @Inject(method = "getBlockExplosionResistance", at = @At("RETURN"), cancellable = true)
    private void avp_human$armoredBattery(
        Explosion explosion,
        BlockGetter reader,
        BlockPos pos,
        BlockState state,
        FluidState fluid,
        CallbackInfoReturnable<Optional<Float>> cir
    ) {
        if (!state.is(HumanBlocks.BATTERY.get())) {
            return;
        }

        if (reader.getBlockEntity(pos) instanceof BatteryBlockEntity battery && battery.isArmored()) {
            var current = cir.getReturnValue().orElse(0.0F);

            cir.setReturnValue(Optional.of(Math.max(current, BatteryBlock.ARMORED_BLAST_RESISTANCE)));
        }
    }
}
