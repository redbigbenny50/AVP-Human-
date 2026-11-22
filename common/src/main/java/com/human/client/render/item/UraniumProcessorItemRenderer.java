package com.human.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.human.HumanResources;

/** A Uranium Processor in the hand, the inventory or on the ground - the machine's geo model in its edition's skin. */
public class UraniumProcessorItemRenderer extends AzItemRenderer {

    public UraniumProcessorItemRenderer(String texture) {
        super(
            AzItemRendererConfig.builder(
                HumanResources.blockGeoModelLocation("uranium_processor"),
                HumanResources.blockTextureLocation(texture)
            )
                .useNewOffset(true)
                .build()
        );
    }
}
