package com.human.client.animation.block;

import com.blib.api.client.animation.v1.animator.AzAnimatorConfig;
import com.blib.api.client.animation.v1.animator.AzBlockAnimator;
import com.blib.api.client.animation.v1.track.AzAnimationTrack;
import com.blib.api.client.animation.v1.track.AzAnimationTrackContainer;
import com.human.HumanResources;
import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * The Uranium Processor's clips ([stated] Nov 12), on three tracks whose bones never overlap - the same split as the
 * gene separator: the glass lid, the rotor with its four lead chambers, and the screen's three readout bars.
 */
public class UraniumProcessorAnimator extends AzBlockAnimator<ElectricMachineBlockEntity> {

    public static final String LID_TRACK = "lid";

    public static final String ROTOR_TRACK = "rotor";

    public static final String SCREEN_TRACK = "screen";

    private static final ResourceLocation ANIMATIONS = HumanResources.blockAnimationLocation("uranium_processor");

    public UraniumProcessorAnimator() {
        super(AzAnimatorConfig.defaultConfig());
    }

    @Override
    public void registerTracks(AzAnimationTrackContainer<ElectricMachineBlockEntity> container) {
        container.add(AzAnimationTrack.builder(this, LID_TRACK).build());
        container.add(AzAnimationTrack.builder(this, ROTOR_TRACK).build());
        container.add(AzAnimationTrack.builder(this, SCREEN_TRACK).build());
    }

    @Override
    public @NotNull ResourceLocation getAnimationLocation(ElectricMachineBlockEntity animatable) {
        return ANIMATIONS;
    }
}
