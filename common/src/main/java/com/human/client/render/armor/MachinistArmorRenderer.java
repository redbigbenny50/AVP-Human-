package com.human.client.render.armor;

import com.blib.api.client.render.v1.armor.AzArmorRenderer;
import com.blib.api.client.render.v1.armor.AzArmorRendererConfig;
import com.human.HumanResources;
import net.minecraft.resources.ResourceLocation;

/**
 * [stated] Nov 16 - the Machinist's welding mask, coveralls and coverall legs, on the colonist work-armour rig (same
 * bones as the electrician and the geneticist), built the same way they are: full armour layers over the colonist with
 * a few small 3D extras. The mask is its own bone, turned up about the hinges on its forehead strap so it lies flipped
 * open on top of his head, never over his face. A wrench and a hammer hang from belt loops at his hips, a pouch with a
 * screwdriver sits on the belt, and he has a collar, rolled cuffs, a chest pocket and knee pads.
 */
public class MachinistArmorRenderer extends AzArmorRenderer {

    private static final ResourceLocation MODEL = HumanResources.location("geo/entity/armor/machinist_armor.geo.json");

    private static final ResourceLocation TEXTURE = HumanResources.location("textures/entity/colonist/profession/machinist_armor.png");

    public MachinistArmorRenderer() {
        super(AzArmorRendererConfig.builder(MODEL, TEXTURE).build());
    }
}
