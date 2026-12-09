package com.human.client.render.armor;

import com.blib.api.client.render.v1.armor.AzArmorRenderer;
import com.blib.api.client.render.v1.armor.AzArmorRendererConfig;
import com.human.HumanResources;
import net.minecraft.resources.ResourceLocation;

/**
 * The Cryotech's red-lensed goggles, white lab coat and coat tails, on the colonist work-armour rig like the other
 * professions. The red goggles and black gloves tell it apart from the Geneticist's coat.
 */
public class CryotechArmorRenderer extends AzArmorRenderer {

    private static final ResourceLocation MODEL = HumanResources.location("geo/entity/armor/cryotech_armor.geo.json");

    private static final ResourceLocation TEXTURE = HumanResources.location("textures/entity/colonist/profession/cryotech_armor.png");

    public CryotechArmorRenderer() {
        super(AzArmorRendererConfig.builder(MODEL, TEXTURE).build());
    }
}
