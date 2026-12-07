package com.human.common.gameplay.worldgen.structure;

import com.blib.api.common.worldgen.v1.JigsawBackedStructure;
import com.human.common.gameplay.worldgen.structure.util.StructureUtil;
import com.human.common.registry.init.HumanStructureTypes;
import com.human.compatibility.avp_alien.AVPAlien;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

public class HumanMobileLabStructure extends JigsawBackedStructure {

    public static final MapCodec<HumanMobileLabStructure> CODEC = RecordCodecBuilder.mapCodec(
        instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter((structure) -> structure.startPool),
            Codec.BOOL.optionalFieldOf("requires_alien", true).forGetter((structure) -> structure.requiresAlien),
            TagKey.codec(Registries.BIOME)
                .optionalFieldOf("excluded_biomes")
                .forGetter((structure) -> structure.excludedBiomes)
        )
            .apply(instance, HumanMobileLabStructure::new)
    );

    /**
     * Dec 7 - the old mobile lab is a xenomorph site, so it only appears with avp_alien. The cryo mobile lab shares
     * this placement (dry, level ground) but is a Cryotech's workplace: its file sets this to false.
     */
    private final boolean requiresAlien;

    /**
     * Dec 7 - biomes the lab is refused in even when the "biomes" tag lets them through. A tag can only add biomes, and
     * the shared snowy tag that brings in other mods' snowy biomes also holds frozen oceans, frozen rivers, snowy
     * beaches, ice spikes and peaks - [stated] Dec 6: no watery ones, no ice spikes, no peaks.
     */
    private final Optional<TagKey<Biome>> excludedBiomes;

    public static final String NAME = "mobile_lab";

    public HumanMobileLabStructure(StructureSettings structureSettings, Holder<StructureTemplatePool> startPool) {
        this(structureSettings, startPool, true, Optional.empty());
    }

    public HumanMobileLabStructure(
        StructureSettings structureSettings,
        Holder<StructureTemplatePool> startPool,
        boolean requiresAlien,
        Optional<TagKey<Biome>> excludedBiomes
    ) {
        super(
            structureSettings,
            startPool,
            Optional.empty(),
            1,
            ConstantHeight.of(VerticalAnchor.absolute(0)),
            false,
            Optional.of(Heightmap.Types.WORLD_SURFACE_WG),
            116,
            List.of(),
            DimensionPadding.ZERO,
            LiquidSettings.APPLY_WATERLOGGING
        );
        this.requiresAlien = requiresAlien;
        this.excludedBiomes = excludedBiomes;
    }

    @Override
    protected @NotNull Optional<GenerationStub> findGenerationPoint(@NotNull GenerationContext generationContext) {
        if (requiresAlien && !AVPAlien.MOD.isLoaded()) {
            return Optional.empty();
        }

        // [stated] Oct 4: the whole site must be dry, not just one corner block.
        if (!StructureUtil.isSiteDry(generationContext)) {
            return Optional.empty();
        }

        // [stated] Oct 28 - no hanging off cliffs or floating: the whole footprint must be within 8 blocks of level,
        // and the structure sits at the footprint's median ground height so the terrain is blended (filled under,
        // carved above) evenly around it. See SiteFit.
        return super.findGenerationPoint(generationContext)
            .filter(stub -> !inExcludedBiome(generationContext, stub))
            .flatMap(stub -> com.human.common.gameplay.worldgen.structure.util.SiteFit.fit(generationContext, stub, MAX_RELIEF, true));
    }

    /** Whether the lab's own spot is in a refused biome. Read the way the game reads a structure's biome. */
    private boolean inExcludedBiome(@NotNull GenerationContext generationContext, @NotNull GenerationStub stub) {
        if (excludedBiomes.isEmpty()) {
            return false;
        }

        var position = stub.position();
        var biome = generationContext.chunkGenerator()
            .getBiomeSource()
            .getNoiseBiome(
                QuartPos.fromBlock(position.getX()),
                QuartPos.fromBlock(position.getY()),
                QuartPos.fromBlock(position.getZ()),
                generationContext.randomState().sampler()
            );

        return biome.is(excludedBiomes.get());
    }

    /** The most the ground may rise across the footprint before the site is refused, in blocks. */
    private static final int MAX_RELIEF = 8;

    @Override
    public @NotNull StructureType<?> type() {
        return HumanStructureTypes.MOBILE_LAB.get();
    }
}
