package com.human.client.render.armor;

import com.blib.api.client.render.v1.armor.AzArmorRenderer;
import com.blib.api.client.render.v1.armor.AzArmorRendererConfig;
import com.human.HumanResources;
import net.minecraft.resources.ResourceLocation;

/**
 * [stated] Nov 17 - the Geologist's hard hat, coat and trousers, on the colonist work-armour rig like the Electrician,
 * Geneticist and Machinist: full armour layers over the colonist with a few small 3D extras. A white hard hat with a
 * ridge, a brim and a headlamp; a slate-blue coat with reflective bands, a belt, sample pouches at both hips, a hand
 * lens on his chest and a rock hammer strapped to his back; canvas trousers with knee pads, the coat's colour carried
 * down to the knee.
 */
public class GeologistArmorRenderer extends AzArmorRenderer {

    private static final ResourceLocation MODEL = HumanResources.location("geo/entity/armor/geologist_armor.geo.json");

    private static final ResourceLocation TEXTURE = HumanResources.location("textures/entity/colonist/profession/geologist_armor.png");

    public GeologistArmorRenderer() {
        super(AzArmorRendererConfig.builder(MODEL, TEXTURE).build());
    }
}
