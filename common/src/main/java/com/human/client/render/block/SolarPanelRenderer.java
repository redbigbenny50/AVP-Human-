package com.human.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.blib.api.client.render.v1.layer.AzAutoGlowingLayer;
import com.human.HumanResources;
import com.human.client.animation.block.SolarPanelAnimator;
import com.human.common.gameplay.block.entity.power.impl.SolarPanelBlockEntity;
import com.human.common.gameplay.block.power.PowerMode;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The solar panel: one texture per power light, an emissive LED layer, and a panel that tracks the sun. The tilt is
 * computed from world time rather than playing the clip, so /time set, sleeping and day-length mods stay in sync. The
 * baked bones are shared by every panel, which is fine because the tilt is set right before each block renders.
 */
public class SolarPanelRenderer extends AzBlockEntityRenderer<SolarPanelBlockEntity> {

    public static final String NAME = "solar_panel";

    private static final String PANEL_BONE = "gPanel";

    /** From the animation file: sunrise 0, sunset 115 degrees about Z. */
    private static final float SUNRISE_ANGLE_DEG = 0.0F;

    private static final float SUNSET_ANGLE_DEG = 115.0F;

    /**
     * Flip to -1 if the panel tracks away from the sun in play; which way is "toward sunrise" depends on how the geo
     * was authored.
     */
    private static final float DIRECTION = 1.0F;

    private static final long DAY_LENGTH = 24000L;

    private static final long SUNRISE = 23000L;

    private static final long SUNSET = 13000L;

    /** Length of a day in ticks measured from sunrise (23000) to sunset (13000) going round the clock. */
    private static final long DAYLIGHT_TICKS = (SUNSET + DAY_LENGTH - SUNRISE) % DAY_LENGTH; // 14000

    private static final float NIGHT_RESET_TICKS = 20.0F;

    private static final ResourceLocation MODEL_LOCATION = HumanResources.blockGeoModelLocation(NAME);

    private static final ResourceLocation TEXTURE_OFF = HumanResources.blockTextureLocation(NAME);

    private static final ResourceLocation TEXTURE_LOW = HumanResources.blockTextureLocation(NAME + "_low");

    private static final ResourceLocation TEXTURE_MED = HumanResources.blockTextureLocation(NAME + "_med");

    private static final ResourceLocation TEXTURE_MAX = HumanResources.blockTextureLocation(NAME + "_max");

    public SolarPanelRenderer() {
        super(
            AzBlockEntityRendererConfig.<SolarPanelBlockEntity>builder($ -> MODEL_LOCATION, SolarPanelRenderer::textureFor)
                .setAnimatorProvider(SolarPanelAnimator::new)
                .setPrerenderEntry(context -> {
                    var panel = context.bakedModel().getBoneOrNull(PANEL_BONE);

                    if (panel != null) {
                        panel.setRotZ(DIRECTION * (float) Math.toRadians(panelAngleDegrees(context.partialTick())));
                    }

                    return context;
                })
                .addRenderLayer(new AzAutoGlowingLayer<>())
                .build()
        );
    }

    /** The lit LED texture for the block's current light; each has a _glowmask beside it holding only the lit pixel. */
    private static ResourceLocation textureFor(SolarPanelBlockEntity blockEntity) {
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

    /**
     * Where the panel points now, in degrees from the sunrise pose: sunrise to sunset angle across daylight, back to
     * sunrise over the first second of night, then held there until sunrise.
     */
    private static float panelAngleDegrees(float partialTick) {
        var level = Minecraft.getInstance().level;

        if (level == null) {
            return SUNRISE_ANGLE_DEG;
        }

        var time = (level.getDayTime() % DAY_LENGTH + partialTick + DAY_LENGTH) % DAY_LENGTH;
        var sinceSunrise = (time - SUNRISE + DAY_LENGTH) % DAY_LENGTH;

        if (sinceSunrise < DAYLIGHT_TICKS) {
            return Mth.lerp((float) (sinceSunrise / DAYLIGHT_TICKS), SUNRISE_ANGLE_DEG, SUNSET_ANGLE_DEG);
        }

        var sinceSunset = (float) (sinceSunrise - DAYLIGHT_TICKS);

        if (sinceSunset < NIGHT_RESET_TICKS) {
            return Mth.lerp(sinceSunset / NIGHT_RESET_TICKS, SUNSET_ANGLE_DEG, SUNRISE_ANGLE_DEG);
        }

        return SUNRISE_ANGLE_DEG;
    }
}
