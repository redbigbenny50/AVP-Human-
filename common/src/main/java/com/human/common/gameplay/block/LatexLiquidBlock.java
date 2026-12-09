package com.human.common.gameplay.block;

import com.human.common.registry.init.block.CoreBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import org.jetbrains.annotations.NotNull;

/**
 * The placed liquid-latex block. Only a source hardens (flowing blocks vanish with it, so a spill never paves the
 * land), on a random tick at {@value #CURE_CHANCE_PER_RANDOM_TICK}: about two minutes on average, in patches.
 * Standing in it gives maximum slowness; landings (no damage, slight bounce) are in {@code FluidFallCushion},
 * since vanilla never asks a liquid about a landing.
 */
public class LatexLiquidBlock extends LiquidBlock {

    /** Slowness is -15% speed per level, so amplifier 5 (Slowness VI) is -90%. */
    public static final int SLOWNESS_AMPLIFIER = 5;

    /**
     * Aliens and predators slow only about half, so a latex pool is no xeno trap. No level is exactly 50%: amplifier
     * 2 (-45%) is the closer one and errs toward letting them out.
     */
    public static final int RESISTANT_SLOWNESS_AMPLIFIER = 2;

    /**
     * Matched by id string, not a sibling tag constant: avp_alien and avp_predator are modCompileOnly, so a string
     * resolves at runtime when the mod is present and is empty when not.
     */
    private static final TagKey<EntityType<?>> XENOMORPHS = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_alien", "xenomorphs")
    );

    private static final TagKey<EntityType<?>> PREDATORS = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_predator", "predators")
    );

    /** Re-applied every tick the entity is inside, so it ends the moment they climb out. */
    private static final int SLOWNESS_DURATION_TICKS = 20;

    public static final float CURE_CHANCE_PER_RANDOM_TICK = 0.5F;

    /** Gentler than {@link LatexBlock}: the liquid gives. Read by {@code FluidFallCushion}. */
    public static final double SURFACE_BOUNCE = 0.08;

    public LatexLiquidBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected boolean isRandomlyTicking(@NotNull BlockState state) {
        return true;
    }

    @Override
    protected void randomTick(
        @NotNull BlockState state,
        @NotNull ServerLevel level,
        @NotNull BlockPos pos,
        @NotNull RandomSource random
    ) {
        // Only a full source cures; a flowing block is latex on its way somewhere.
        if (state.getValue(LEVEL) != 0) {
            return;
        }

        if (random.nextFloat() >= CURE_CHANCE_PER_RANDOM_TICK) {
            return;
        }

        level.setBlockAndUpdate(pos, CoreBlocks.LATEX_BLOCK.get().defaultBlockState());
    }

    @Override
    protected void entityInside(
        @NotNull BlockState state,
        @NotNull Level level,
        @NotNull BlockPos pos,
        @NotNull Entity entity
    ) {
        super.entityInside(state, level, pos, entity);

        if (level.isClientSide || !(entity instanceof LivingEntity living)) {
            return;
        }

        var amplifier = isResistant(living) ? RESISTANT_SLOWNESS_AMPLIFIER : SLOWNESS_AMPLIFIER;

        living.addEffect(
            new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOWNESS_DURATION_TICKS, amplifier, true, false)
        );
    }

    /** Xenomorphs and yautja wade out of latex; everything else is stuck in it. */
    private static boolean isResistant(LivingEntity living) {
        var type = living.getType();

        return type.is(XENOMORPHS) || type.is(PREDATORS);
    }

    // No fallOn / updateEntityAfterFallOn here: vanilla calls them on the solid block landed on, never a liquid.
    // Landing rules live in FluidFallCushion (via MixinEntity_FluidFallCushion) on both loaders.
}
