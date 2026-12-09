package com.human.client.animation.block;

import com.blib.api.client.animation.v1.animator.AzAnimatorConfig;
import com.blib.api.client.animation.v1.animator.AzBlockAnimator;
import com.blib.api.client.animation.v1.track.AzAnimationTrack;
import com.blib.api.client.animation.v1.track.AzAnimationTrackContainer;
import com.human.HumanResources;
import com.human.common.gameplay.block.entity.power.impl.HydroelectricGeneratorBlockEntity;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * Carries the wheel's clips ({@code heg.forwardspin}, {@code heg.backspin}, {@code heg.hold}). Nothing dispatches them:
 * {@link com.human.client.render.block.HydroelectricGeneratorRenderer} spins the wheel from world time so neighbouring
 * sections never drift out of phase. To go back to clip-driven spinning, remove the renderer's rotY code.
 */
public class HydroelectricGeneratorAnimator extends AzBlockAnimator<HydroelectricGeneratorBlockEntity> {

    private static final ResourceLocation ANIMATIONS = HumanResources.blockAnimationLocation("hydroelectric_generator");

    public HydroelectricGeneratorAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerTracks(
        AzAnimationTrackContainer<HydroelectricGeneratorBlockEntity> animationControllerContainer
    ) {
        animationControllerContainer.add(
            AzAnimationTrack.builder(this, "base_controller")
                .build()
        );
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(HydroelectricGeneratorBlockEntity animatable) {
        return ANIMATIONS;
    }
}
