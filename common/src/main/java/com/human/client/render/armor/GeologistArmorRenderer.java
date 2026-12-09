package com.human.client.render.armor;

import com.blib.api.client.render.v1.armor.AzArmorRenderer;
import com.blib.api.client.render.v1.armor.AzArmorRendererConfig;
import com.human.HumanResources;
import net.minecraft.resources.ResourceLocation;

/**
 * The Geologist's hard hat, coat and trousers, on the colonist work-armour rig like the other professions: full armour
 * layers plus a few small 3D extras (headlamp, sample pouches, hand lens, rock hammer, knee pads).
 */
public class GeologistArmorRenderer extends AzArmorRenderer {

    private static final ResourceLocation MODEL = HumanResources.location("geo/entity/armor/geologist_armor.geo.json");

    private static final ResourceLocation TEXTURE = HumanResources.location("textures/entity/colonist/profession/geologist_armor.png");

    public GeologistArmorRenderer() {
        super(AzArmorRendererConfig.builder(MODEL, TEXTURE).build());
    }
}
