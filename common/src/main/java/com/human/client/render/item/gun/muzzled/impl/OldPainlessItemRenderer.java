package com.human.client.render.item.gun.muzzled.impl;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.item.pipeline.AzItemRendererPipelineContext;
import com.human.client.animation.item.OldPainlessAnimator;
import com.human.client.render.item.gun.muzzled.MuzzledGunItemRenderer;
import com.human.client.render.layer.OldPainlessHeatLayer;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;

public class OldPainlessItemRenderer extends MuzzledGunItemRenderer {

    private static final String BARREL_BONE_NAME = "gBarrel";

    private static final double BARREL_SPIN_RADIANS_PER_TICK = 2.8D;

    /*
     * Only the top barrel fires, so only gFlash (the top station's flash; flash bones are fixed to the gun, not the
     * spinning cluster) is driven. The other five are hidden explicitly every frame: bones outside this list keep their
     * baked visibility and would always show.
     */
    private static final List<String> MUZZLE_FLASH_BONE_NAME_LIST = List.of("gFlash");

    private static final List<String> UNUSED_MUZZLE_FLASH_BONE_NAMES = List.of(
        "gFlash2",
        "gFlash3",
        "gFlash4",
        "gFlash5",
        "gFlash6"
    );

    public OldPainlessItemRenderer(String name) {
        super(
            name,
            MUZZLE_FLASH_BONE_NAME_LIST,
            createOldPainlessPrerender(),
            config -> config
                .addRenderLayer(new OldPainlessHeatLayer())
                .setAnimatorProvider(OldPainlessAnimator::new)
        );
    }

    private static Function<AzRendererPipelineContext<UUID, ItemStack>, AzRendererPipelineContext<UUID, ItemStack>> createOldPainlessPrerender() {
        return context -> {
            // Only the top barrel's flash is ever drawn (see MUZZLE_FLASH_BONE_NAME_LIST).
            for (var boneName : UNUSED_MUZZLE_FLASH_BONE_NAMES) {
                var bone = context.bakedModel().getBoneOrNull(boneName);

                if (bone != null) {
                    bone.setHidden(true);
                }
            }

            var itemStack = context.animatable();
            // GUI, ground, frame and head renders get a still gun. The barrel angle is static and the baked model is
            // shared by every render of this item, so the bones must be actively reset here, not just skipped, or the
            // icons spin and flash along with the held gun.
            if (!isHandRender(context)) {
                var restingBarrel = context.bakedModel().getBoneOrNull(BARREL_BONE_NAME);

                if (restingBarrel != null) {
                    restingBarrel.setRotZ(0.0F);
                }

                MUZZLE_FLASH_BONE_NAME_LIST.forEach(muzzleFlashBoneName -> {
                    var maybeBone = context.bakedModel().getBoneOrNull(muzzleFlashBoneName);

                    if (maybeBone != null) {
                        maybeBone.setHidden(true);
                    }
                });

                return context;
            }

            var gameTime = getGameTime();
            var isFiring = itemStack.getOrDefault(HumanDataComponents.IS_FIRING.get(), false);
            var muzzleFlashDuration = itemStack.getOrDefault(HumanDataComponents.MUZZLE_FLASH_DURATION_IN_TICKS.get(), 0);
            var shouldShowMuzzleFlash = isFiring
                && muzzleFlashDuration > 0
                && gameTime != Long.MIN_VALUE
                && gameTime % 2L == 0L;
            var barrel = context.bakedModel().getBoneOrNull(BARREL_BONE_NAME);

            if (barrel != null) {
                barrel.setRotZ(barrelRotation(itemStack, gameTime));
            }

            MUZZLE_FLASH_BONE_NAME_LIST.forEach(muzzleFlashBoneName -> {
                var maybeBone = context.bakedModel().getBoneOrNull(muzzleFlashBoneName);

                if (maybeBone != null) {
                    maybeBone.setHidden(!shouldShowMuzzleFlash);
                }
            });

            return context;
        };
    }

    private static long getGameTime() {
        var level = Minecraft.getInstance().level;

        return level == null ? Long.MIN_VALUE : level.getGameTime();
    }

    /**
     * The only driver of gBarrel's spin; don't also drive it from the barrelspin clips, or two rotations fight and the
     * model ghosts. Ramps with the server's spin phase: up to full over {@value #SPIN_UP_TICKS} ticks while spinning up,
     * full while looping, coasting down over {@value #SPIN_DOWN_TICKS} ticks once stopped. The angle is accumulated, not
     * derived from game time, so speed changes don't make it jump.
     */
    private static float barrelRotation(ItemStack itemStack, long gameTime) {
        if (gameTime == Long.MIN_VALUE) {
            return 0.0F;
        }

        var phase = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), 0);
        var speed = switch (phase) {
            case 1 -> {
                // Ramp across the shoot delay. lastFireTick is stamped every tick the trigger is held, so the
                // elapsed count restarts cleanly on each fresh pull.
                var elapsed = gameTime - itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_LAST_FIRE_TICK.get(), 0);
                yield (float) Math.min(1.0D, Math.max(0.0D, elapsed / (double) SPIN_UP_TICKS));
            }
            case 2 -> 1.0F;
            default -> {
                var since = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_DOWN_TICK.get(), Integer.MAX_VALUE);
                yield since >= SPIN_DOWN_TICKS ? 0.0F : 1.0F - (since / (float) SPIN_DOWN_TICKS);
            }
        };

        if (speed <= 0.0F) {
            accumulatedAngle = 0.0D;
            lastGameTime = gameTime;
            return 0.0F;
        }

        // Advance once per tick, not per frame: the prerender runs every render frame, which would make the spin
        // speed depend on framerate.
        var elapsedTicks = gameTime - lastGameTime;

        if (elapsedTicks > 0L) {
            lastGameTime = gameTime;
            accumulatedAngle = (accumulatedAngle + BARREL_SPIN_RADIANS_PER_TICK * speed * elapsedTicks) % (Math.PI * 2.0D);
        }

        return (float) accumulatedAngle;
    }

    /** Matches GunData.OLD_PAINLESS's shoot delay of 20 ticks - full speed as the first round fires. */
    private static final int SPIN_UP_TICKS = 20;

    /** Coast-down length, about animation.barrelspindown's 13.3 ticks. */
    private static final int SPIN_DOWN_TICKS = 14;

    /** Integrated angle - see barrelRotation. Static because the renderer is a singleton per item type. */
    private static double accumulatedAngle;

    /** The tick the angle last advanced on, so per-frame calls advance it only once per tick. */
    private static long lastGameTime;

    /**
     * True only for the four in-hand transforms; everything else renders a still gun.
     * {@code AzItemRendererPipelineContext} already fixes its type parameters, so the instanceof takes none.
     */
    private static boolean isHandRender(AzRendererPipelineContext<UUID, ItemStack> context) {
        if (!(context instanceof AzItemRendererPipelineContext itemContext)) {
            return false;
        }

        return switch (itemContext.getTransformType()) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND ->
                true;
            default -> false;
        };
    }
}
