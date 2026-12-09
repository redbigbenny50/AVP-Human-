package com.human.common.gameplay.worldgen.structure.util;

import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.NotNull;

public class StructureUtil {

    /** Spacing of the water samples across a structure's site, in blocks from its centre. */
    private static final int FOOTPRINT_STEP = 12;

    /**
     * Whether the whole site is dry: samples a 3x3 grid {@value #FOOTPRINT_STEP} blocks apart around the centre and
     * refuses the site if any is water, so camps don't generate in lakes. Stops at the first wet sample.
     */
    public static boolean isSiteDry(@NotNull Structure.GenerationContext generationContext) {
        var chunkPos = generationContext.chunkPos();
        var centreX = chunkPos.getMiddleBlockX();
        var centreZ = chunkPos.getMiddleBlockZ();

        for (int dx = -FOOTPRINT_STEP; dx <= FOOTPRINT_STEP; dx += FOOTPRINT_STEP) {
            for (int dz = -FOOTPRINT_STEP; dz <= FOOTPRINT_STEP; dz += FOOTPRINT_STEP) {
                if (isWaterAt(generationContext, centreX + dx, centreZ + dz)) {
                    return false;
                }
            }
        }

        return true;
    }

    /** Whether the top of the raw terrain at (x, z) is water. The raw column holds only stone, water and air. */
    private static boolean isWaterAt(@NotNull Structure.GenerationContext generationContext, int x, int z) {
        var generator = generationContext.chunkGenerator();
        var surfaceY = generator.getFirstOccupiedHeight(
            x,
            z,
            Heightmap.Types.WORLD_SURFACE_WG,
            generationContext.heightAccessor(),
            generationContext.randomState()
        );
        var column = generator.getBaseColumn(x, z, generationContext.heightAccessor(), generationContext.randomState());
        return column.getBlock(surfaceY).getFluidState().is(FluidTags.WATER);
    }

    /** Water this deep or deeper at a sample counts as DEEP: a lake, river or ocean edge, not a marsh. */
    private static final int DEEP_WATER_BLOCKS = 3;

    /** How many of the nine samples may be deep water before a site is refused. */
    private static final int MAX_DEEP_SAMPLES = 3;

    /**
     * Whether a site is mostly shallow, for the swamp and jungle mining camps, where {@link #isSiteDry} would refuse
     * almost every site. Refuses only deep water ({@value #DEEP_WATER_BLOCKS}+ blocks) at the centre or at more than
     * {@value #MAX_DEEP_SAMPLES} of the nine samples. Stops as soon as the answer is known.
     */
    public static boolean isSiteMostlyShallow(@NotNull Structure.GenerationContext generationContext) {
        var chunkPos = generationContext.chunkPos();
        var centreX = chunkPos.getMiddleBlockX();
        var centreZ = chunkPos.getMiddleBlockZ();
        var deepSamples = 0;

        for (int dx = -FOOTPRINT_STEP; dx <= FOOTPRINT_STEP; dx += FOOTPRINT_STEP) {
            for (int dz = -FOOTPRINT_STEP; dz <= FOOTPRINT_STEP; dz += FOOTPRINT_STEP) {
                if (!isDeepWaterAt(generationContext, centreX + dx, centreZ + dz)) {
                    continue;
                }
                if ((dx == 0 && dz == 0) || ++deepSamples > MAX_DEEP_SAMPLES) {
                    return false;
                }
            }
        }

        return true;
    }

    /**
     * Whether the raw terrain at (x, z) has at least {@value #DEEP_WATER_BLOCKS} blocks of water from its surface down.
     */
    private static boolean isDeepWaterAt(@NotNull Structure.GenerationContext generationContext, int x, int z) {
        var generator = generationContext.chunkGenerator();
        var heightAccessor = generationContext.heightAccessor();
        var surfaceY = generator.getFirstOccupiedHeight(
            x,
            z,
            Heightmap.Types.WORLD_SURFACE_WG,
            heightAccessor,
            generationContext.randomState()
        );
        var column = generator.getBaseColumn(x, z, heightAccessor, generationContext.randomState());

        for (int depth = 0; depth < DEEP_WATER_BLOCKS; depth++) {
            var y = surfaceY - depth;
            if (y < heightAccessor.getMinBuildHeight() || !column.getBlock(y).getFluidState().is(FluidTags.WATER)) {
                return false;
            }
        }

        return true;
    }

    /** @deprecated tests a single block only - use {@link #isSiteDry}. Kept so nothing else that calls it breaks. */
    @Deprecated
    public static boolean hasAtLeast1NonWaterCorner(@NotNull Structure.GenerationContext generationContext) {
        var chunkPos = generationContext.chunkPos();
        return !isWaterAt(generationContext, chunkPos.getBlockX(0), chunkPos.getBlockZ(0));
    }

    private StructureUtil() {
        throw new UnsupportedOperationException();
    }
}
