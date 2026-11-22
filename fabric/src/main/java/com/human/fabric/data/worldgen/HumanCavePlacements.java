package com.human.fabric.data.worldgen;

import com.human.common.registry.key.HumanPlacedFeatureKeys;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.RarityFilter;

import java.util.ArrayList;

public class HumanCavePlacements {

    public static void bootstrap(BootstrapContext<PlacedFeature> registry) {
        var configuredFeatureLookup = registry.lookup(Registries.CONFIGURED_FEATURE);

        registry.register(HumanPlacedFeatureKeys.AUTUNITE_GEODE, createAutuniteGeodePlacement(configuredFeatureLookup));
    }

    private static PlacedFeature createAutuniteGeodePlacement(HolderGetter<ConfiguredFeature<?, ?>> configuredFeatureLookup) {
        var modifiers = new ArrayList<PlacementModifier>();

        modifiers.add(RarityFilter.onAverageOnceEvery(12));
        modifiers.add(HeightRangePlacement.uniform(VerticalAnchor.aboveBottom(6), VerticalAnchor.absolute(30)));
        modifiers.add(InSquarePlacement.spread());
        modifiers.add(BiomeFilter.biome());

        return new PlacedFeature(configuredFeatureLookup.getOrThrow(HumanCaveConfigurations.AUTUNITE_GEODE), modifiers);
    }
}
