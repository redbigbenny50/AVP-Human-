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
 * The Uranium Processor: its geo model in the edition's skin plus a full-bright glow pass by machine state - OFF
 * nothing, ON the green power LED, WORKING the LED, screen bars, amber lamps and chamber heat. The glow sheets
 * share the model's UV space (see {@link AzOverlayTextureLayer}).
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
