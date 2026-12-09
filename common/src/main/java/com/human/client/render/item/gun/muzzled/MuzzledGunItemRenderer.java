package com.human.client.render.item.gun.muzzled;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.blib.api.client.render.v1.item.pipeline.AzItemRendererPipelineContext;
import com.human.HumanResources;
import com.human.client.effect.VoxelGunEffects;
import com.human.client.input.GunZoomHandler;
import com.human.common.gameplay.item.GunItem;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.item.HumanGunItems;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;

public abstract class MuzzledGunItemRenderer extends AzItemRenderer {

    private static final List<String> DEFAULT_MUZZLE_FLASH_BONE_LIST = List.of("gFlash");

    protected MuzzledGunItemRenderer(String name, UnaryOperator<AzItemRendererConfig.Builder> configBuilderUnaryOperator) {
        this(name, DEFAULT_MUZZLE_FLASH_BONE_LIST, configBuilderUnaryOperator);
    }

    protected MuzzledGunItemRenderer(
        String name,
        List<String> muzzleFlashBoneNames,
        Function<AzRendererPipelineContext<UUID, ItemStack>, AzRendererPipelineContext<UUID, ItemStack>> extraPrerender,
        UnaryOperator<AzItemRendererConfig.Builder> configBuilderUnaryOperator
    ) {
        super(
            configBuilderUnaryOperator.apply(
                AzItemRendererConfig.builder(
                    HumanResources.itemGeoModelLocation(name),
                    HumanResources.itemTextureLocation(name)
                )
                    // Set inside the operator as a default: the per-gun configBuilderUnaryOperator runs after it and
                    // may override it (M42A3SniperRifleItemRenderer does).
                    .setShouldAnimateInContext(MuzzledGunItemRenderer::animatesInContext)
            )
                // TODO: An AzureLib bug prevents glow layers from working with "item w/ player arms" animations.
                // Uncomment this once that bug is fixed.
                // .addRenderLayer(new AzAutoGlowingLayer<>())
                .useNewOffset(true)
                // No gun animates outside the player's hands. Animation state is per stack, so without this a firing
                // gun also animates its own hotbar icon. Per-gun renderers may override (see the call site).
                .setPrerenderEntry(createMuzzleFlashPrerender(muzzleFlashBoneNames, extraPrerender))
                .build()
        );
    }

    protected MuzzledGunItemRenderer(
        String name,
        List<String> muzzleFlashBoneNames,
        UnaryOperator<AzItemRendererConfig.Builder> configBuilderUnaryOperator
    ) {
        this(name, muzzleFlashBoneNames, context -> context, configBuilderUnaryOperator);
    }

    private static Function<AzRendererPipelineContext<UUID, ItemStack>, AzRendererPipelineContext<UUID, ItemStack>> createMuzzleFlashPrerender(
        List<String> muzzleFlashBoneNames,
        Function<AzRendererPipelineContext<UUID, ItemStack>, AzRendererPipelineContext<UUID, ItemStack>> extraPrerender
    ) {
        return context -> {
            var itemStack = context.animatable();
            var hideScopedGun = shouldHideScopedGun(context);
            // Hand renders only: the baked model is shared by every render of the item, so a flash lit for the GUI
            // pass showed on every icon of that gun. Done in the base class so every muzzled gun gets it.
            var shouldShowMuzzleFlash = isHandRender(context) && shouldShowMuzzleFlash(itemStack);

            if (hideScopedGun) {
                context.bakedModel().getTopLevelBones().forEach(bone -> bone.setHidden(true));
                return context;
            }

            context.bakedModel().getTopLevelBones().forEach(bone -> bone.setHidden(false));

            // Hide the rig's leftArm/rightArm placeholder cubes every frame. BLib only hides them while an animation
            // plays, so after a zoom or reload they drew as big flat boxes; the skin arm still shows when animating.
            for (var armBoneName : RIG_ARM_BONES) {
                var armBone = context.bakedModel().getBoneOrNull(armBoneName);

                if (armBone != null) {
                    armBone.setHidden(true);
                }
            }

            muzzleFlashBoneNames.forEach(muzzleFlashBoneName -> {
                var maybeBone = context.bakedModel().getBoneOrNull(muzzleFlashBoneName);

                if (maybeBone != null) {
                    maybeBone.setHidden(!shouldShowMuzzleFlash);
                }
            });

            return extraPrerender.apply(context);
        };
    }

    /**
     * True only for the four in-hand transforms. {@code AzItemRendererPipelineContext} already fixes its type
     * arguments, so the instanceof takes none.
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

    /** BLib's skin-arm bones (AzItemArmRenderUtil's names): stand-ins for the player's arm, never drawn as cubes. */
    private static final List<String> RIG_ARM_BONES = List.of("leftArm", "rightArm");

    private static boolean shouldHideScopedGun(AzRendererPipelineContext<UUID, ItemStack> context) {
        return context instanceof AzItemRendererPipelineContext itemContext
            && isFirstPerson(itemContext.getTransformType())
            && isHiddenDuringScopedAim(context.animatable());
    }

    private static boolean isHiddenDuringScopedAim(ItemStack itemStack) {
        var minecraft = Minecraft.getInstance();
        var item = itemStack.getItem();

        return item == HumanGunItems.M42A3_SNIPER_RIFLE.get() && GunZoomHandler.isUsingSniper(minecraft);
    }

    private static boolean isFirstPerson(ItemDisplayContext transformType) {
        return transformType == ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
            || transformType == ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
    }

    private static boolean shouldShowMuzzleFlash(ItemStack itemStack) {
        var muzzleFlashDuration = itemStack.getOrDefault(HumanDataComponents.MUZZLE_FLASH_DURATION_IN_TICKS.get(), 0);
        var isLit = muzzleFlashDuration > 0 || VoxelGunEffects.hasLocalMuzzleFlash(itemStack);

        return isLit && isInStrobeOnPhase(itemStack);
    }

    /**
     * Strobes the flash for opted-in fire modes that fire faster than their flash lasts, which would otherwise show as
     * one continuous flame. Driven by game time, not renderer state, since one renderer serves every copy of the gun.
     */
    private static boolean isInStrobeOnPhase(ItemStack itemStack) {
        if (!(itemStack.getItem() instanceof GunItem gunItem)) {
            return true;
        }

        var strobeIntervalInTicks = gunItem.getGunConfig().getDefaultFireMode().muzzleFlashStrobeIntervalInTicks();

        if (strobeIntervalInTicks <= 0) {
            return true;
        }

        var level = Minecraft.getInstance().level;

        if (level == null) {
            return true;
        }

        return (level.getGameTime() / strobeIntervalInTicks) % 2L == 0L;
    }

    /**
     * Guns animate only in the four in-hand transforms; GUI icons, dropped stacks, item frames and heads stay at the
     * rest pose. An allow-list, because a dropped or framed gun shouldn't mirror whatever someone nearby is firing.
     */
    private static boolean animatesInContext(ItemDisplayContext transformType) {
        return switch (transformType) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND ->
                true;
            default -> false;
        };
    }
}
