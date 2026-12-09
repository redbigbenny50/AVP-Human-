package com.human.common.gameplay.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Hardened latex: a cushion that absorbs the whole fall but returns only {@value #BOUNCE_FACTOR} of the impact, so you
 * hop a little and settle (slime returns all of it). A crouching player gets the plain vanilla landing, as on slime.
 * Unlike slime it does not slow walkers; the wall hold is per-entity state kept outside this class.
 */
public class LatexBlock extends Block {

    public static final MapCodec<LatexBlock> CODEC = simpleCodec(LatexBlock::new);

    /** How much of the landing speed comes back, as a fraction of what slime would return. */
    public static final double BOUNCE_FACTOR = 0.15;

    public LatexBlock(Properties properties) {
        super(properties);
    }

    @Override
    public @NotNull MapCodec<LatexBlock> codec() {
        return CODEC;
    }

    @Override
    public void fallOn(
        @NotNull Level level,
        @NotNull BlockState state,
        @NotNull BlockPos pos,
        @NotNull Entity entity,
        float fallDistance
    ) {
        if (entity.isSuppressingBounce()) {
            super.fallOn(level, state, pos, entity, fallDistance);
            return;
        }

        // The 0.0F multiplier is what actually cancels the damage; the call still fires the fall event so anything
        // listening for a landing (advancements, mob AI) still sees it.
        entity.causeFallDamage(fallDistance, 0.0F, level.damageSources().fall());
    }

    @Override
    public void updateEntityAfterFallOn(@NotNull BlockGetter level, @NotNull Entity entity) {
        if (entity.isSuppressingBounce()) {
            super.updateEntityAfterFallOn(level, entity);
            return;
        }

        var movement = entity.getDeltaMovement();

        if (movement.y >= 0.0) {
            return;
        }

        // Non-living things keep slime's slightly deader bounce, scaled the same way.
        var damping = entity instanceof LivingEntity ? BOUNCE_FACTOR : BOUNCE_FACTOR * 0.8;

        entity.setDeltaMovement(movement.x, -movement.y * damping, movement.z);
    }
}
