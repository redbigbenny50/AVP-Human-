package com.human.fabric.mixin;

import com.human.common.gameplay.acid.AcidFluid;
import com.human.common.registry.init.HumanFluids;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric only: avp_human's liquids (latex, honey, cryofluid and the xeno acids) are swum in and drowned in, as on
 * NeoForge, where each has a FluidType saying so. On Fabric the game only knows water and lava, so entities fell
 * straight through these and never ran out of air. Here: every one of them drowns and moves you like water, and the
 * acids can be swum up through (the thick ones can't, as on NeoForge). They still don't put fires out.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_HumanFluidPhysics {

    @Shadow
    protected boolean jumping;

    /** Air runs out with the head in one of these liquids, as in water. */
    @ModifyExpressionValue(
        method = "baseTick",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEyeInFluid(Lnet/minecraft/tags/TagKey;)Z")
    )
    private boolean avp_human$drownInHumanFluids(boolean original) {
        if (original) {
            return true;
        }

        var self = (LivingEntity) (Object) this;
        var eye = BlockPos.containing(self.getX(), self.getEyeY(), self.getZ());
        var fluid = self.level().getFluidState(eye);

        return avp_human$isHumanFluid(fluid.getType()) && self.getEyeY() < eye.getY() + fluid.getHeight(self.level(), eye);
    }

    /** Moves through these liquids with water's drag and slow sinking, not as through air. */
    @ModifyExpressionValue(
        method = "travel",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isInWater()Z")
    )
    private boolean avp_human$moveThroughHumanFluids(boolean original) {
        return original || avp_human$bodyFluid((LivingEntity) (Object) this) != null;
    }

    /** Jumping in an acid swims up, as in water (vanilla's jumpInLiquid step). Latex, honey and cryofluid don't. */
    @Inject(method = "travel", at = @At("HEAD"))
    private void avp_human$swimUpThroughAcid(CallbackInfo callback) {
        var self = (LivingEntity) (Object) this;

        if (!jumping || self.isInWater() || self.isInLava()) {
            return;
        }

        var fluid = avp_human$bodyFluid(self);

        if (fluid != null && fluid.getType() instanceof AcidFluid) {
            self.setDeltaMovement(self.getDeltaMovement().add(0.0D, 0.04D, 0.0D));
        }
    }

    /** The human liquid the entity's body is in (at its feet or its middle), or null. */
    @Unique
    private static @org.jetbrains.annotations.Nullable FluidState avp_human$bodyFluid(Entity entity) {
        var level = entity.level();

        for (var y : new double[] { entity.getY() + 0.1D, entity.getY() + entity.getBbHeight() * 0.5D }) {
            var pos = BlockPos.containing(entity.getX(), y, entity.getZ());
            var fluid = level.getFluidState(pos);

            if (!fluid.isEmpty() && avp_human$isHumanFluid(fluid.getType()) && y < pos.getY() + fluid.getHeight(level, pos)) {
                return fluid;
            }
        }

        return null;
    }

    @Unique
    private static boolean avp_human$isHumanFluid(Fluid fluid) {
        return fluid instanceof AcidFluid
            || fluid.isSame(HumanFluids.LATEX.get())
            || fluid.isSame(HumanFluids.HONEY.get())
            || fluid.isSame(HumanFluids.CRYOFLUID.get());
    }
}
