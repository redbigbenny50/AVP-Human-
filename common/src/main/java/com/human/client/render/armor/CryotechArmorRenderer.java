package com.human.client.render.armor;

import com.blib.api.client.render.v1.armor.AzArmorRenderer;
import com.blib.api.client.render.v1.armor.AzArmorRendererConfig;
import com.human.HumanResources;
import net.minecraft.resources.ResourceLocation;

/**
 * [stated] Dec 2 - the Cryotech's goggles, coat and coat tails, on the colonist work-armour rig like the Electrician,
 * Geneticist, Machinist and Geologist: [stated] "the look of the job I think would need a lab coat think black gloves
 * maybe red google". Red-lensed goggles worn over the eyes on a black strap; a white insulated lab coat with an
 * ice-blue collar and cuffs, a cryo badge, a belt, black gloves and a frosted canister clipped at the hip; the coat's
 * tails down the legs. Told apart from the Geneticist's coat at a glance by the red goggles and the black gloves.
 */
public class CryotechArmorRenderer extends AzArmorRenderer {

    private static final ResourceLocation MODEL = HumanResources.location("geo/entity/armor/cryotech_armor.geo.json");

    private static final ResourceLocation TEXTURE = HumanResources.location("textures/entity/colonist/profession/cryotech_armor.png");

    public CryotechArmorRenderer() {
        super(AzArmorRendererConfig.builder(MODEL, TEXTURE).build());
    }
}
