package com.human.client.render.item;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.human.common.gameplay.storage.CrateType;

/**
 * A crate in the hand, inventory or on the ground. The geo is full crate size and is shrunk to one block by the item
 * model's display transforms, not here: the geo item renderer scales before centring, which would push it off centre.
 */
public class CrateItemRenderer extends AzItemRenderer {

    public CrateItemRenderer(CrateType type) {
        super(AzItemRendererConfig.builder(type.modelLocation(), type.textureLocation()).useNewOffset(true).build());
    }
}
