package com.human.client.effect;

import com.human.common.registry.key.HumanBiomeKeys;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.biome.Biome;

/**
 * Gives leaves that ignore the biome foliage colour (spruce, birch, cherry, azalea, many modded leaves) the fallout
 * tint anyway, by post-processing every leaf colour at lookup time ({@code MixinBlockColors_NukedFoliage}).
 * <p>
 * A {@link ColorResolver} is used because the tint getter is a render-chunk snapshot with no biome access; the resolver
 * goes through vanilla's thread-safe {@code BlockTintCache}, and returns a weight so vanilla's biome blending fades the
 * tint in at the zone's edge.
 */
public final class NukedFoliageTint {

    /** Full strength inside the fallout biome, nothing outside it; vanilla blends the values between. */
    private static final int FULL_WEIGHT = 255;

    /**
     * Must be one shared instance: {@code ClientLevel.getBlockTint} looks the resolver up by identity in its cache map,
     * so a fresh lambda per call would miss the cache and throw.
     */
    public static final ColorResolver FALLOUT_WEIGHT_RESOLVER = NukedFoliageTint::weightFor;

    private NukedFoliageTint() {
        throw new UnsupportedOperationException();
    }

    private static int weightFor(Biome biome, double x, double z) {
        return biome.getSpecialEffects()
            .getFoliageColorOverride()
            .map(NukedFoliageTint::isFalloutOverride)
            .orElse(Boolean.FALSE)
                ? FULL_WEIGHT
                : 0;
    }

    /**
     * Identifies the fallout biome by its foliage override rather than by biome key, because a {@link ColorResolver}
     * receives the {@link Biome} itself and not a holder it could match a key against.
     */
    private static boolean isFalloutOverride(int override) {
        return override == HumanBiomeKeys.NUKED_FOLIAGE_COLOR;
    }

    /**
     * What {@code BlockColors.getColor} returns for a block with no colour handler (-1, drawn as white). Such leaves
     * carry their colour in the texture.
     */
    private static final int NO_TINT = 0xFFFFFF;

    /**
     * How far a texture-coloured leaf is pulled toward the fallout colour. Not 100%: the pixel is texture x tint, so a
     * full fallout tint on an already coloured texture crushes it to near-black.
     */
    private static final float UNTINTED_LEAF_STRENGTH = 0.52F;

    /**
     * The colour a leaf should render. Already biome-tinted leaves keep their colour, fixed tints are replaced by the
     * fallout colour, and untinted leaves get a partial pull. Decided from the returned colour, not the block, so it
     * works for any mod's trees.
     *
     * @param originalColor what the normal handler returned; {@code -1} (white) when there was no handler
     */
    public static int applyTo(int originalColor, BlockAndTintGetter level, BlockPos pos) {
        var weight = level.getBlockTint(pos, FALLOUT_WEIGHT_RESOLVER);

        if (weight <= 0) {
            return originalColor;
        }

        var falloutColor = BiomeColors.getAverageFoliageColor(level, pos);

        // 1. Already pulling the biome's colour - it IS the fallout colour here.
        if ((originalColor & 0xFFFFFF) == (falloutColor & 0xFFFFFF)) {
            return originalColor;
        }

        // 3. No handler: the texture carries the colour, so pull it only part of the way.
        var destination = (originalColor & 0xFFFFFF) == NO_TINT
            ? blend(NO_TINT, falloutColor, Math.round(UNTINTED_LEAF_STRENGTH * FULL_WEIGHT))
            // 2. A real fixed tint: replace it outright.
            : falloutColor;

        return blend(originalColor, destination, Math.min(weight, FULL_WEIGHT));
    }

    private static int blend(int from, int to, int weight) {
        var t = weight / (float) FULL_WEIGHT;

        return channel(from, to, t, 16) << 16 | channel(from, to, t, 8) << 8 | channel(from, to, t, 0);
    }

    private static int channel(int from, int to, float t, int shift) {
        return Mth.clamp(Math.round(Mth.lerp(t, (from >> shift) & 0xFF, (to >> shift) & 0xFF)), 0, 0xFF);
    }
}
