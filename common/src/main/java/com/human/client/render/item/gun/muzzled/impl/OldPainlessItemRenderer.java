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
     * model ghosts. Ramps with the server's spin phase: up to full over {@value #SPIN_UP_TICKS} ticks while spinning
     * up, full while looping, coasting down over {@value #SPIN_DOWN_TICKS} ticks once stopped. The angle is
     * accumulated, not derived from game time, so speed changes don't make it jump.
     */
    private static float barrelRotation(ItemStack itemStack, long gameTime) {
        if (gameTime == Long.MIN_VALUE) {
            return 0.0F;
        }

        var spin = spinFor(itemStack, gameTime);
        var phase = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), 0);

        // The spin-up ramp starts when this client first sees the gun spinning up, on this client's clock. It used to
        // subtract the server's holder tick count from the world's game time, two different clocks, so the ramp jumped
        // straight to full speed (or stayed still in a young world).
        if (phase == 1) {
            if (spin.spinUpStart == Long.MIN_VALUE) {
                spin.spinUpStart = gameTime;
            }
        } else {
            spin.spinUpStart = Long.MIN_VALUE;
        }

        var speed = switch (phase) {
            case 1 -> {
                var elapsed = gameTime - spin.spinUpStart;
                yield (float) Math.min(1.0D, Math.max(0.0D, elapsed / (double) SPIN_UP_TICKS));
            }
            case 2 -> 1.0F;
            default -> {
                var since = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_DOWN_TICK.get(), Integer.MAX_VALUE);
                yield since >= SPIN_DOWN_TICKS ? 0.0F : 1.0F - (since / (float) SPIN_DOWN_TICKS);
            }
        };

        if (speed <= 0.0F) {
            spin.angle = 0.0D;
            spin.lastGameTime = gameTime;
            return 0.0F;
        }

        // Advance once per tick, not per frame: the prerender runs every render frame, which would make the spin
        // speed depend on framerate.
        var elapsedTicks = gameTime - spin.lastGameTime;

        if (elapsedTicks > 0L) {
            spin.lastGameTime = gameTime;
            spin.angle = (spin.angle + BARREL_SPIN_RADIANS_PER_TICK * speed * Math.min(elapsedTicks, 20L)) % (Math.PI * 2.0D);
        }

        return (float) spin.angle;
    }

    /** One gun's spin on this client. */
    private static final class Spin {

        private double angle;

        private long lastGameTime;

        private long spinUpStart = Long.MIN_VALUE;

        private long lastSeen;
    }

    /**
     * Each gun's own spin, by its animation id (the shared item id for a gun with none). One shared angle meant an idle
     * Old Painless anywhere in view reset it every frame, freezing a spinning one.
     */
    private static final java.util.Map<UUID, Spin> SPINS = new java.util.HashMap<>();

    private static Spin spinFor(ItemStack itemStack, long gameTime) {
        var id = itemStack.get(com.blib.mod.common.registry.init.BLibDataComponents.AZ_ID.get());
        var key = id != null ? id : SHARED_SPIN_KEY;

        // Forget guns not drawn for a while, and everything when the clock went back (another world).
        if (gameTime % 200L == 0L || gameTime < lastPruneTime) {
            SPINS.values().removeIf(spin -> gameTime - spin.lastSeen > 200L || gameTime < spin.lastSeen);
        }
        lastPruneTime = gameTime;

        var spin = SPINS.computeIfAbsent(key, k -> {
            var fresh = new Spin();
            fresh.lastGameTime = gameTime;
            return fresh;
        });
        spin.lastSeen = gameTime;
        return spin;
    }

    private static final UUID SHARED_SPIN_KEY = UUID.nameUUIDFromBytes(
        "avp_human:old_painless_spin".getBytes(java.nio.charset.StandardCharsets.UTF_8)
    );

    private static long lastPruneTime;

    /** Matches GunData.OLD_PAINLESS's shoot delay of 20 ticks - full speed as the first round fires. */
    private static final int SPIN_UP_TICKS = 20;

    /** Coast-down length, about animation.barrelspindown's 13.3 ticks. */
    private static final int SPIN_DOWN_TICKS = 14;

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
