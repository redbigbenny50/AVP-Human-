package com.human.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.human.HumanResources;

/**
 * A geo item with no animator (the armor case). {@code useNewOffset(true)} is required: without it
 * {@code AzItemRendererPipeline} lifts the model 0.51 blocks, and the item model's {@code display} values were authored
 * against a model sitting at 0, like every other avp_human item renderer.
 */
public class SimpleItemRenderer extends AzItemRenderer {

    public SimpleItemRenderer(String path) {
        super(
            AzItemRendererConfig.builder(HumanResources.itemGeoModelLocation(path), HumanResources.itemTextureLocation(path))
                .useNewOffset(true)
                .build()
        );
    }
}
