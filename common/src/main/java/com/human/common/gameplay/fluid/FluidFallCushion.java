package com.human.common.gameplay.fluid;

import com.human.common.gameplay.block.LatexLiquidBlock;
import com.human.common.registry.init.HumanFluids;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * What landing in one of our liquids does to a fall, called from {@code MixinEntity_FluidFallCushion} as an entity
 * touches the ground, before vanilla deals damage. Latex absorbs the fall and bounces slightly (sneaking skips both);
 * honey halves the damage. It cannot live on the liquid block: {@code fallOn} goes to the supporting block, and the
 * fall is applied before {@code entityInside} runs. The liquid checked is the one at the entity's feet, so it only
 * counts when sitting over solid ground.
 */
public final class FluidFallCushion {

    /** Honey halves fall damage. */
    public static final float HONEY_DAMAGE_FACTOR = 0.5F;

    private FluidFallCushion() {}

    /**
     * @return the upward speed to bounce the entity back with once vanilla has stopped it on the ground, or 0 for no
     *         bounce. It cannot be applied here: straight after this, the ground block's
     *         {@code updateEntityAfterFallOn} zeroes the entity's vertical speed, so the mixin applies it after that
     *         call.
     */
    public static double onLanding(Entity entity) {
        if (entity.fallDistance <= 0.0F) {
            return 0.0D;
        }

        var fluid = entity.level().getFluidState(entity.blockPosition());

        if (fluid.isEmpty()) {
            return 0.0D;
        }

        var type = fluid.getType();

        if (type.isSame(HumanFluids.LATEX.get())) {
            // Sneaking lands normally, as on a slime block: full fall, no bounce.
            if (entity.isSuppressingBounce()) {
                return 0.0D;
            }

            var impact = entity.getDeltaMovement().y;

            entity.resetFallDistance();

            return impact < 0.0D ? -impact * LatexLiquidBlock.SURFACE_BOUNCE : 0.0D;
        }

        if (type.isSame(HumanFluids.HONEY.get())) {
            entity.fallDistance = scaledFall(entity, entity.fallDistance, HONEY_DAMAGE_FACTOR);
        }

        return 0.0D;
    }

    /**
     * The fall distance that deals {@code factor} of this fall's damage. Only the part past the safe fall distance is
     * scaled, since vanilla subtracts that first.
     */
    static float scaledFall(Entity entity, float fallDistance, float factor) {
        var safe = entity instanceof LivingEntity living
            ? (float) living.getAttributeValue(Attributes.SAFE_FALL_DISTANCE)
            : 3.0F;

        if (fallDistance <= safe) {
            return fallDistance;
        }

        return safe + (fallDistance - safe) * factor;
    }
}
