package com.human.client.render.cryo;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * UV scale that gives the frost texture the same density on every mob (copied from avp_predator's NetTextureScale). The
 * overlay samples through the mob's own UVs, so a bigger sheet stretches it; vanilla is 16 texels per block on every
 * mob, so scaling by {@code sheetSize / BASELINE} evens it out. Sizes come from the PNG header, read once per texture;
 * an unreadable one falls back to the baseline.
 */
public final class FrostTextureScale {

    /** The sheet size everything is normalised to; most mobs use 64, so most need no correction. */
    private static final float BASELINE = 64.0F;

    private static final Map<ResourceLocation, Float> CACHE = new ConcurrentHashMap<>();

    private FrostTextureScale() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@return the UV multiplier that makes this mob's overlay match everything else's} Takes a function because
     * {@code getTextureLocation} is protected on the render layer.
     */
    public static <T> float forEntity(T entity, java.util.function.Function<T, ResourceLocation> texture) {
        var location = texture.apply(entity);

        return location == null ? 1.0F : CACHE.computeIfAbsent(location, FrostTextureScale::measure);
    }

    private static float measure(ResourceLocation texture) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(texture);

        if (resource.isEmpty()) {
            return 1.0F;
        }

        try (var stream = resource.get().open(); var image = NativeImage.read(stream)) {
            return image.getWidth() / BASELINE;
        } catch (Exception exception) {
            // Swallowed on purpose: one mob's undecodable texture must not take down the render thread.
            return 1.0F;
        }
    }

    /** Must be called on resource reload: a pack can swap a mob's texture for one of a different size. */
    public static void clear() {
        CACHE.clear();
    }
}
