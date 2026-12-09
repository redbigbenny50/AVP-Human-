package com.human.common.gameplay.gene.infusion;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Icon and timer for a player's temporary gene infusion. It does nothing each tick: the genes live in the gene manager,
 * and {@link PlayerGeneInfusion} removes them once this effect is gone (time up, milk, or respawn).
 */
public class GeneInfusionEffect extends MobEffect {

    private static final int COLOUR = 0x5FB86A;

    public GeneInfusionEffect() {
        super(MobEffectCategory.NEUTRAL, COLOUR);
    }
}
