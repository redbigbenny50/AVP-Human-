package com.human.common.gameplay.item.gun.animation.dispatcher.impl;

import com.blib.api.client.animation.v1.command.AzCommand;
import com.blib.api.client.animation.v1.command.AzTarget;
import com.blib.api.client.animation.v1.command.play_behavior.AzPlayBehaviors;
import com.human.common.gameplay.item.gun.animation.dispatcher.GunAnimationDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * The chem thrower's clips. The reload is two events with the selection wheel between: UNLOAD (remove, purge, then
 * idle; the looping purge is queued as three play-once passes) and INSERT (insert, then idle). BLib only draws the
 * player's arms while the track holds an animation, so every one-shot is a sequence ending in the looping idle.
 * {@code fire} loops while the trigger is held and is not restarted each shot.
 */
public class ChemThrowerAnimationDispatcher implements GunAnimationDispatcher {

    public static final ChemThrowerAnimationDispatcher INSTANCE = new ChemThrowerAnimationDispatcher();

    public static final String CONTROLLER_MAIN = "main";

    public static final String ANIMATION_IDLE = "idle.loop";

    public static final String ANIMATION_FIRE = "fire";

    public static final String ANIMATION_REMOVE = "reload.remove";

    private static final String ANIMATION_PURGE = "reload.purge";

    public static final String ANIMATION_INSERT = "reload.insert";

    private static final AzCommand<ItemStack> IDLE = AzCommand.<ItemStack>idempotent()
        .play(AzTarget.track(CONTROLLER_MAIN), ANIMATION_IDLE, AzPlayBehaviors.LOOP)
        .build();

    private static final AzCommand<ItemStack> SHOOT = AzCommand.<ItemStack>idempotent()
        .play(AzTarget.track(CONTROLLER_MAIN), ANIMATION_FIRE, AzPlayBehaviors.LOOP)
        .build();

    private static final AzCommand<ItemStack> UNLOAD = AzCommand.<ItemStack>replay()
        .playSequence(
            AzTarget.track(CONTROLLER_MAIN),
            sequence -> sequence
                .queue(ANIMATION_REMOVE, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_PURGE, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_PURGE, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_PURGE, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_IDLE, properties -> properties.withPlayBehavior(AzPlayBehaviors.LOOP))
        )
        .build();

    private static final AzCommand<ItemStack> INSERT = AzCommand.<ItemStack>replay()
        .playSequence(
            AzTarget.track(CONTROLLER_MAIN),
            sequence -> sequence
                .queue(ANIMATION_INSERT, properties -> properties.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
                .queue(ANIMATION_IDLE, properties -> properties.withPlayBehavior(AzPlayBehaviors.LOOP))
        )
        .build();

    private ChemThrowerAnimationDispatcher() {}

    @Override
    public void idle(Entity entity, ItemStack itemStack) {
        if (entity.level().isClientSide()) {
            IDLE.dispatchForItem(entity, itemStack);
        }
    }

    @Override
    public void shoot(Entity entity, ItemStack itemStack) {
        if (entity.level().isClientSide()) {
            SHOOT.dispatchForItem(entity, itemStack);
        }
    }

    public void unload(Entity entity, ItemStack itemStack) {
        if (entity.level().isClientSide()) {
            UNLOAD.dispatchForItem(entity, itemStack);
        }
    }

    public void insert(Entity entity, ItemStack itemStack) {
        if (entity.level().isClientSide()) {
            INSERT.dispatchForItem(entity, itemStack);
        }
    }
}
