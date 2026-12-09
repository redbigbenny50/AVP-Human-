package com.human.common.gameplay.worldgen.structure;

import com.blib.api.common.worldgen.v1.JigsawBackedStructure;
import com.human.common.gameplay.worldgen.structure.util.StructureUtil;
import com.human.common.registry.init.HumanStructureTypes;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.heightproviders.ConstantHeight;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.DimensionPadding;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Optional;

/**
 * The swamp and jungle mining camps, plus the G7 outpost and both junkyards; the start pool picks which. Shallow water
 * is allowed ({@link StructureUtil#isSiteMostlyShallow}) but deep water is not. Camp files load through
 * {@link GroundedSinglePoolElement} at ground level 10 so the camp's grass replaces the top block (level with water
 * over marsh). The beard_box fill builds ground up under the footprint, so relief up to {@value #MAX_RELIEF} blocks is
 * allowed: plateaus pass, sharp peaks fail.
 */
public class HumanMiningCampStructure extends JigsawBackedStructure {

    public static final MapCodec<HumanMiningCampStructure> CODEC = RecordCodecBuilder.mapCodec(
        instance -> instance.group(
            settingsCodec(instance),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter((structure) -> structure.startPool)
        )
            .apply(instance, HumanMiningCampStructure::new)
    );

    public static final String NAME = "mining_camp";

    public HumanMiningCampStructure(
        Structure.StructureSettings structureSettings,
        Holder<StructureTemplatePool> startPool
    ) {
        super(
            structureSettings,
            startPool,
            Optional.empty(),
            2,
            ConstantHeight.of(VerticalAnchor.absolute(0)),
            false,
            Optional.of(Heightmap.Types.WORLD_SURFACE_WG),
            80,
            List.of(),
            DimensionPadding.ZERO,
            LiquidSettings.APPLY_WATERLOGGING
        );
    }

    @Override
    protected @NotNull Optional<GenerationStub> findGenerationPoint(@NotNull GenerationContext generationContext) {
        if (!StructureUtil.isSiteMostlyShallow(generationContext)) {
            return Optional.empty();
        }

        // The whole footprint must be within MAX_RELIEF blocks of level, and the structure sits at the footprint's
        // median ground height so the terrain is blended evenly around it. See SiteFit.
        return super.findGenerationPoint(generationContext)
            .flatMap(stub -> com.human.common.gameplay.worldgen.structure.util.SiteFit.fit(generationContext, stub, MAX_RELIEF, false));
    }

    /** The most the ground may rise across the footprint before the site is refused, in blocks. */
    private static final int MAX_RELIEF = 16;

    @Override
    public @NotNull StructureType<?> type() {
        return HumanStructureTypes.MINING_CAMP.get();
    }
}
