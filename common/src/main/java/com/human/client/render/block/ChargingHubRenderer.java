package com.human.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.human.HumanResources;
import com.human.client.render.layer.AzOverlayTextureLayer;
import com.human.common.gameplay.block.entity.power.impl.ChargingHubBlockEntity;
import net.minecraft.resources.ResourceLocation;

/**
 * The charging hub, drawn in three passes over one model: base texture, the animated plate, and the plate's emissive
 * glow. A layer can't swap the baked model, so each overlay uses the same UVs and is transparent everywhere except
 * the part it paints. The body's own glow mask goes through {@code AzAutoGlowingLayer} as usual.
 */
public class ChargingHubRenderer extends AzBlockEntityRenderer<ChargingHubBlockEntity> {

    public static final String NAME = "charging_hub";

    private static final ResourceLocation MODEL_LOCATION = HumanResources.blockGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE = HumanResources.blockTextureLocation(NAME);

    /**
     * The animated plate is six separate frame textures ({@code _plate_0} to {@code _plate_5}, same for the glow),
     * stepped by game time. Not one strip with a {@code .mcmeta}: this overlay layer would draw a strip whole, squashed
     * onto the plate.
     */
    private static final int PLATE_FRAMES = 6;

    private static final int PLATE_FRAME_TICKS = 3;

    private static final ResourceLocation[] PLATE = frames(NAME + "_plate_");

    private static final ResourceLocation[] PLATE_GLOW = frames(NAME + "_plate_glow_");

    private static ResourceLocation[] frames(String prefix) {
        var frames = new ResourceLocation[PLATE_FRAMES];

        for (int frame = 0; frame < PLATE_FRAMES; frame++) {
            frames[frame] = HumanResources.blockTextureLocation(prefix + frame);
        }

        return frames;
    }

    /** The plate frame showing now, the same for every charging hub (as the strip's animation was). */
    private static int plateFrame() {
        var level = net.minecraft.client.Minecraft.getInstance().level;

        return level == null ? 0 : (int) (level.getGameTime() / PLATE_FRAME_TICKS % PLATE_FRAMES);
    }

    /**
     * Where the pad item sits, from the {@code item_mount} bone in charging_hub.geo.json (pivot [0, 12.5, -4.5]) in
     * block space. Hard-coded because the bone is static; update these if the model's bone moves.
     */
    private static final float MOUNT_X = 0.0F;

    private static final float MOUNT_Y = 12.5F / 16.0F;

    private static final float MOUNT_Z = 4.5F / 16.0F;

    /** Must match the plate/item_mount rotation in charging_hub.geo.json, or the pad item sits through the plate. */
    private static final float MOUNT_TILT_DEGREES = 45.0F;

    /** Shrunk to sit on the plate rather than dominate it. */
    private static final float PAD_ITEM_SCALE = 0.4F;

    /**
     * Draws whatever is on the charging pad, at the {@code item_mount} bone. Runs after super.render so the model is
     * already posed for this frame, and in its own pushPose/popPose so later block entities aren't affected.
     */
    @Override
    public void render(
        ChargingHubBlockEntity blockEntity,
        float partialTick,
        com.mojang.blaze3d.vertex.@org.jetbrains.annotations.NotNull PoseStack poseStack,
        net.minecraft.client.renderer.@org.jetbrains.annotations.NotNull MultiBufferSource bufferSource,
        int packedLight,
        int packedOverlay
    ) {
        super.render(blockEntity, partialTick, poseStack, bufferSource, packedLight, packedOverlay);

        var stack = blockEntity.getPadItem();

        if (stack.isEmpty()) {
            return;
        }

        var minecraft = net.minecraft.client.Minecraft.getInstance();
        var facing = blockEntity.getBlockState().hasProperty(com.human.common.gameplay.block.power.ChargingHubBlock.FACING)
            ? blockEntity.getBlockState().getValue(com.human.common.gameplay.block.power.ChargingHubBlock.FACING)
            : net.minecraft.core.Direction.NORTH;

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.5D, 0.5D);
        // Turn with the block, so the pad stays on the angled FACE whichever way it was placed.
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-facing.toYRot()));
        poseStack.translate(MOUNT_X, MOUNT_Y, MOUNT_Z);
        poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(MOUNT_TILT_DEGREES));
        poseStack.scale(PAD_ITEM_SCALE, PAD_ITEM_SCALE, PAD_ITEM_SCALE);

        minecraft.getItemRenderer()
            .renderStatic(
                stack,
                net.minecraft.world.item.ItemDisplayContext.FIXED,
                packedLight,
                packedOverlay,
                poseStack,
                bufferSource,
                blockEntity.getLevel(),
                0
            );

        poseStack.popPose();
    }

    public ChargingHubRenderer() {
        super(
            AzBlockEntityRendererConfig.<ChargingHubBlockEntity>builder($ -> MODEL_LOCATION, $ -> TEXTURE)
                .addRenderLayer(new com.blib.api.client.render.v1.layer.AzAutoGlowingLayer<>())
                // The overlay layer must not use a translucent render type: it writes depth for transparent pixels
                // and punches holes in the model.
                .addRenderLayer(new AzOverlayTextureLayer<>($ -> PLATE[plateFrame()], false))
                .addRenderLayer(new AzOverlayTextureLayer<>($ -> PLATE_GLOW[plateFrame()], true))
                .build()
        );
    }
}
