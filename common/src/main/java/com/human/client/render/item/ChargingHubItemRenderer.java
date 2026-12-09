package com.human.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.human.HumanResources;

/**
 * The Energy Storage Unit in hand, in the GUI and on the ground. Its block model is {@code builtin/entity}, drawn only
 * by its block-entity renderer, so without this the item renders as nothing. No scale override: the geo is exactly one
 * block tall.
 */
public class ChargingHubItemRenderer extends AzItemRenderer {

    public static final String NAME = "charging_hub";

    public ChargingHubItemRenderer() {
        super(
            AzItemRendererConfig.builder(HumanResources.blockGeoModelLocation(NAME), HumanResources.blockTextureLocation(NAME))
                .useNewOffset(true)
                .build()
        );
    }
}
