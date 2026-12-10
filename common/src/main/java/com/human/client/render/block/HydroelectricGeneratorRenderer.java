package com.human.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.blib.api.client.render.v1.layer.AzAutoGlowingLayer;
import com.human.HumanResources;
import com.human.client.animation.block.HydroelectricGeneratorAnimator;
import com.human.common.gameplay.block.entity.power.impl.HydroelectricGeneratorBlockEntity;
import com.human.common.gameplay.block.power.HydroelectricGeneratorBlock;
import com.human.common.gameplay.block.power.PowerMode;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * A wheel section: the touching side plates hide so neighbours read as one long wheel, and every section turns in step.
 * The spin is computed from world time rather than played as a clip, so sections placed at different moments never run
 * out of phase and the 25/50/100% speeds are exact. {@code gPanelLeft} and {@code gPanelRight} are hidden per side from
 * the two neighbours along the axle.
 */
public class HydroelectricGeneratorRenderer extends AzBlockEntityRenderer<HydroelectricGeneratorBlockEntity> implements com.human.client.render.OversizedRender<HydroelectricGeneratorBlockEntity> {

    public static final String NAME = "hydroelectric_generator";

    private static final String ROOT_BONE = "root";

    /**
     * Zero on purpose: the authored model is already centred on its block. Its span y -0.50..+1.50 puts the hub (the
     * cable port) at the block's middle, and the block is placed one higher so the port sits a full block up.
     */
    private static final float MODEL_LIFT_PIXELS = 0.0F;

    /** Named for where the water comes from: water at the back plays backspin. */
    /** Must match the track registered in HydroelectricGeneratorAnimator. */
    private static final String TRACK_NAME = "base_controller";

    private static final String FORWARD_CLIP = "heg.forwardspin";

    private static final String BACK_CLIP = "heg.backspin";

    private static final String HOLD_CLIP = "heg.hold";

    private static final String TURBINE_BONE = "gTurbine";

    private static final String PANEL_LEFT_BONE = "gPanelLeft";

    private static final String PANEL_RIGHT_BONE = "gPanelRight";

    /** The clips turn the wheel once per second at full speed. */
    private static final float TICKS_PER_TURN = 20.0F;

    /** Low 25%, med 50%, max 100%. */
    private static final float LOW_SPEED = 0.25F;

    private static final float MED_SPEED = 0.5F;

    private static final float MAX_SPEED = 1.0F;

    private static final ResourceLocation MODEL_LOCATION = HumanResources.blockGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE_OFF = HumanResources.blockTextureLocation(NAME);

    private static final ResourceLocation TEXTURE_LOW = HumanResources.blockTextureLocation(NAME + "_low");

    private static final ResourceLocation TEXTURE_MED = HumanResources.blockTextureLocation(NAME + "_med");

    private static final ResourceLocation TEXTURE_MAX = HumanResources.blockTextureLocation(NAME + "_max");

    public HydroelectricGeneratorRenderer() {
        super(
            AzBlockEntityRendererConfig.<HydroelectricGeneratorBlockEntity>builder(
                $ -> MODEL_LOCATION,
                HydroelectricGeneratorRenderer::textureFor
            )
                .setAnimatorProvider(HydroelectricGeneratorAnimator::new)
                .setPrerenderEntry(context -> {
                    var blockEntity = context.animatable();

                    // With gTurbine's [180, 0, 90] roll the wheel spans y -0.50..+1.50 blocks. The block is placed one
                    // higher instead of
                    // offsetting the model, so the bottom blade sits at ground level and the hub a block above it.
                    var root = context.bakedModel().getBoneOrNull(ROOT_BONE);

                    if (root != null) {
                        root.setPosY(MODEL_LIFT_PIXELS);
                    }

                    // The spin is procedural: an animation resets bone state each frame, and both this prerender entry
                    // and a layer's
                    // preRender run before it, so playing clips would wipe the plates' setHidden flags.
                    var turbine = context.bakedModel().getBoneOrNull(TURBINE_BONE);

                    if (turbine != null) {
                        turbine.setRotY(spinAngleRadians(blockEntity, context.partialTick()));
                    }

                    // gPanelLeft pairs with the -axle neighbour and gPanelRight with the +axle one, whatever their
                    // names suggest.
                    // Interior sections hide both plates either way, so only the two ends of a wheel show a wrong
                    // mapping; check both
                    // ends before changing this.
                    applyPlateVisibility(context.bakedModel().getBoneOrNull(PANEL_LEFT_BONE), blockEntity, true);
                    applyPlateVisibility(context.bakedModel().getBoneOrNull(PANEL_RIGHT_BONE), blockEntity, false);

                    return context;
                })
                .addRenderLayer(new AzAutoGlowingLayer<>())
                .build()
        );
    }

    /**
     * Overrides {@code shouldRenderOffScreen}, not NeoForge's {@code getRenderBoundingBox}, which does not exist on
     * Fabric. The blades reach about two blocks past the centre cube, so without this the far end of a long wheel
     * blinks out at the screen edge.
     */
    @Override
    public boolean shouldRenderOffScreen(HydroelectricGeneratorBlockEntity blockEntity) {
        return true;
    }

    private static ResourceLocation textureFor(HydroelectricGeneratorBlockEntity blockEntity) {
        var state = blockEntity.getBlockState();

        if (!state.hasProperty(PowerMode.PROPERTY)) {
            return TEXTURE_OFF;
        }

        return switch (state.getValue(PowerMode.PROPERTY)) {
            case OFF -> TEXTURE_OFF;
            case LOW -> TEXTURE_LOW;
            case MED -> TEXTURE_MED;
            case MAX -> TEXTURE_MAX;
        };
    }

    /** Hide the plate on a side that touches another section of the same wheel. */
    private static void applyPlateVisibility(
        com.blib.api.client.model.v1.AzBone plate,
        HydroelectricGeneratorBlockEntity blockEntity,
        boolean leftSide
    ) {
        if (plate == null) {
            return;
        }

        var level = blockEntity.getLevel();
        var state = blockEntity.getBlockState();

        if (level == null || !state.hasProperty(HydroelectricGeneratorBlock.FACING)) {
            plate.setHidden(false);
            return;
        }

        // Worked out at most once a second per section and kept on the block entity: the wheel-start test walks back
        // along the axle, so doing it every frame for every section cost the square of the wheel's length.
        var now = level.getGameTime();

        if (
            blockEntity.platesCheckedAt == Long.MIN_VALUE || now - blockEntity.platesCheckedAt >= 20L || now < blockEntity.platesCheckedAt
        ) {
            blockEntity.platesCheckedAt = now;
            blockEntity.leftPlateJoined = isJoined(level, blockEntity, state, true);
            blockEntity.rightPlateJoined = isJoined(level, blockEntity, state, false);
        }

        plate.setHidden(leftSide ? blockEntity.leftPlateJoined : blockEntity.rightPlateJoined);
    }

    private static boolean isJoined(
        net.minecraft.world.level.Level level,
        HydroelectricGeneratorBlockEntity blockEntity,
        net.minecraft.world.level.block.state.BlockState state,
        boolean leftSide
    ) {
        var axle = state.getValue(HydroelectricGeneratorBlock.FACING).getClockWise();
        var neighbour = blockEntity.getBlockPos().relative(leftSide ? axle.getOpposite() : axle);

        // A wheel is capped at MAX_SECTIONS, so a longer run is cut into separate wheels, each closing its end with a
        // plate.
        // "The later of the two along +axle" is the neighbour for the right plate and this section for the left one; a
        // plate
        // hides only when the neighbour is a section and that later one is not itself a wheel start.
        return HydroelectricGeneratorBlockEntity.isSection(level, neighbour, state)
            && !HydroelectricGeneratorBlockEntity.isWheelStart(
                level,
                leftSide ? blockEntity.getBlockPos() : neighbour,
                state,
                axle
            );
    }

    /**
     * The angle every section of every wheel is at right now: world time times the wheel's own speed and direction.
     * Sections agree because they all read the same clock, never because they were started together.
     */
    private static float spinAngleRadians(HydroelectricGeneratorBlockEntity blockEntity, float partialTick) {
        var spin = blockEntity.getSpin();
        var state = blockEntity.getBlockState();

        if (spin == 0 || !state.hasProperty(PowerMode.PROPERTY)) {
            return 0.0F;
        }

        var speed = switch (state.getValue(PowerMode.PROPERTY)) {
            case LOW -> LOW_SPEED;
            case MED -> MED_SPEED;
            case MAX -> MAX_SPEED;
            case OFF -> 0.0F;
        };

        if (speed <= 0.0F) {
            return 0.0F;
        }

        var level = Minecraft.getInstance().level;

        if (level == null) {
            return 0.0F;
        }

        var ticks = (float) (level.getGameTime() % 100000L) + partialTick;
        var turns = ticks * speed / TICKS_PER_TURN;

        return (float) (spin * turns * 2.0 * Math.PI % (2.0 * Math.PI));
    }

    /** The wheel's blades reach about two blocks past the centre cube. */
    @Override
    public net.minecraft.world.phys.AABB renderBox(HydroelectricGeneratorBlockEntity wheel) {
        return new net.minecraft.world.phys.AABB(wheel.getBlockPos()).inflate(3.0D);
    }
}
