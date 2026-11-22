package com.human.client.render.block;

import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.human.HumanResources;
import com.human.client.animation.block.UraniumProcessorAnimator;
import com.human.client.render.layer.AzOverlayTextureLayer;
import com.human.common.gameplay.block.entity.machine.ElectricMachineBlockEntity;
import com.human.common.gameplay.block.power.machine.ElectricMachineBlock;
import com.human.common.gameplay.uranium.UraniumProcessorBlock;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * The Uranium Processor ([stated] Nov 12): its geo model in its edition's skin, plus a full-bright glow pass chosen by
 * the machine's state - the same rule as every machine's power LED:
 * <ul>
 * <li>OFF (no power): nothing glows;</li>
 * <li>ON (powered, idle): only the power LED, green;</li>
 * <li>WORKING: the LED, the three screen bars, the amber lamps and the heat in the four lead chambers.</li>
 * </ul>
 * The glow sheets are in the model's own UV space, transparent everywhere else, so the overlay paints only those parts
 * (see {@link AzOverlayTextureLayer}). Full-bright on both loaders, so they read at night on Fabric too.
 */
public class UraniumProcessorRenderer extends AzBlockEntityRenderer<ElectricMachineBlockEntity> {

    private static final ResourceLocation MODEL = HumanResources.blockGeoModelLocation("uranium_processor");

    private static final ResourceLocation GLOW_POWERED = HumanResources.blockTextureLocation("uranium_processor_glow_powered");

    private static final ResourceLocation GLOW_WORKING = HumanResources.blockTextureLocation("uranium_processor_glow_working");

    public UraniumProcessorRenderer() {
        super(
            AzBlockEntityRendererConfig.<ElectricMachineBlockEntity>builder($ -> MODEL, UraniumProcessorRenderer::textureFor)
                .setAnimatorProvider(UraniumProcessorAnimator::new)
                .addRenderLayer(new AzOverlayTextureLayer<>(UraniumProcessorRenderer::glowFor, true))
                .build()
        );
    }

    public static ResourceLocation textureFor(ElectricMachineBlockEntity machine) {
        var id = machine.getBlockState().getBlock() instanceof UraniumProcessorBlock block ? block.edition().id : "uranium_processor";
        return HumanResources.blockTextureLocation(id);
    }

    private static @Nullable ResourceLocation glowFor(ElectricMachineBlockEntity machine) {
        var state = machine.getBlockState();

        if (!state.hasProperty(ElectricMachineBlock.STATE)) {
            return null;
        }

        return switch (state.getValue(ElectricMachineBlock.STATE)) {
            case OFF -> null;
            case ON -> GLOW_POWERED;
            case WORKING -> GLOW_WORKING;
        };
    }
}
