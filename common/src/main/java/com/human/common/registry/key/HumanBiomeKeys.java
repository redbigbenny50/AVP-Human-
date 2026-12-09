package com.human.common.registry.key;

import com.human.HumanResources;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

public class HumanBiomeKeys {

    public static final ResourceKey<Biome> NUKED_BIOME = create("nuked_biome");

    /**
     * The fallout biome's foliage colour override, #904141. Shared by the biome definition and the leaf tint, which
     * gets a raw Biome rather than a holder and so recognises the biome by this colour.
     */
    public static final int NUKED_FOLIAGE_COLOR = 9453889;

    private static ResourceKey<Biome> create(String id) {
        return ResourceKey.create(Registries.BIOME, HumanResources.location(id));
    }
}
