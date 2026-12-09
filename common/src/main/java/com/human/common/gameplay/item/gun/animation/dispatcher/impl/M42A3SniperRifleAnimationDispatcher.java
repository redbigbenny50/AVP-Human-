package com.human.common.gameplay.item.gun.animation.dispatcher.impl;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.human.common.gameplay.item.gun.animation.dispatcher.GunAnimationDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public class M42A3SniperRifleAnimationDispatcher implements GunAnimationDispatcher {

    public static final M42A3SniperRifleAnimationDispatcher INSTANCE = new M42A3SniperRifleAnimationDispatcher();

    public static final String CONTROLLER_MAIN = "main";

    private static final String ANIMATION_IDLE = "animation.idle";

    private static final String ANIMATION_RECHAMBER = "animation.rechamber";

    private static final String ANIMATION_SHOOT = "animation.shoot";

    private static final AzCommand<ItemStack> IDLE = AzCommand.<ItemStack>idempotent()
        .play(AzTarget.track(CONTROLLER_MAIN), ANIMATION_IDLE, AzPlayBehaviors.LOOP)
        .build();

    private static final String ANIMATION_RELOAD = "animation.reload";

    /**
     * Each one-shot is a sequence ending in the looping idle on the same track. BLib draws the player's arms at this
     * rig's arm bones while the track holds a clip, so an empty track after a shot leaves the arms at the rest pose
     * filling the camera view.
     */
    private static final AzCommand<ItemStack> SHOOT = AzCommand.<ItemStack>replay()
        .playSequence(
            AzTarget.track(CONTROLLER_MAIN),
            sequence -> sequence
                .queue(ANIMATION_SHOOT, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_RECHAMBER, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_IDLE, properties -> properties.withPlayBehavior(AzPlayBehaviors.LOOP))
        )
        .build();

    private static final AzCommand<ItemStack> RELOAD = AzCommand.<ItemStack>replay()
        .playSequence(
            AzTarget.track(CONTROLLER_MAIN),
            sequence -> sequence
                .queue(ANIMATION_RELOAD, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_IDLE, properties -> properties.withPlayBehavior(AzPlayBehaviors.LOOP))
        )
        .build();

    @Override
    public void idle(Entity entity, ItemStack itemStack) {
        if (!entity.level().isClientSide()) {
            return;
        }

        IDLE.dispatchForItem(entity, itemStack);
    }

    @Override
    public void reload(Entity entity, ItemStack itemStack) {
        if (!entity.level().isClientSide()) {
            return;
        }

        RELOAD.dispatchForItem(entity, itemStack);
    }

    @Override
    public void shoot(Entity entity, ItemStack itemStack) {
        if (!entity.level().isClientSide()) {
            return;
        }

        SHOOT.dispatchForItem(entity, itemStack);
    }

    private M42A3SniperRifleAnimationDispatcher() {}
}
