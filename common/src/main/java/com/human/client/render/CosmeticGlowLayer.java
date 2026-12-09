package com.human.client.render;

import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzAutoGlowingLayer;
import com.blib.api.client.texture.v1.AzAbstractTexture;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BLib's glow layer for cosmetic pieces, drawn only when the skin's {@code _glowmask} exists and has a visible pixel.
 * <p>
 * BLib crashes on an empty glowmask, and with no glowmask at all it glows the whole base texture, so pieces without a
 * usable one get no glow. Each glowmask is checked once and remembered. Render thread only.
 */
public class CosmeticGlowLayer<K, T> extends AzAutoGlowingLayer<K, T> {

    private static final Map<ResourceLocation, Boolean> USABLE = new ConcurrentHashMap<>();

    @Override
    public void render(AzRendererPipelineContext<K, T> context) {
        // A lamp switched off (LIT false) does not glow either.
        if (
            (Object) context.animatable() instanceof com.human.common.gameplay.cosmetic.CosmeticBlockEntity decor
                && decor.getBlockState().hasProperty(com.human.common.gameplay.cosmetic.CosmeticFunctions.LIT)
                && !decor.getBlockState().getValue(com.human.common.gameplay.cosmetic.CosmeticFunctions.LIT)
        ) {
            return;
        }
        var texture = context.rendererPipeline().config().textureLocation(context.currentEntity(), context.animatable());
        if (texture != null && hasGlow(texture)) {
            super.render(context);
        }
    }

    /**
     * Whether the glowmask BLib would use for {@code texture} exists and lights at least one pixel.
     * <p>
     * Builds the name with {@code appendToPath} only: {@code getEmissiveResource} would register and load the texture,
     * which crashes on an empty glowmask. Nothing here may load it.
     */
    public static boolean hasGlow(ResourceLocation texture) {
        return USABLE.computeIfAbsent(AzAbstractTexture.appendToPath(texture, "_glowmask"), CosmeticGlowLayer::check);
    }

    private static boolean check(ResourceLocation glowmask) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(glowmask);
        if (resource.isEmpty()) {
            return false;
        }
        try (var in = resource.get().open(); var image = NativeImage.read(in)) {
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    // NativeImage pixels are ABGR: alpha is the top byte.
                    if ((image.getPixelRGBA(x, y) >>> 24) != 0) {
                        return true;
                    }
                }
            }
            return false;
        } catch (IOException exception) {
            return false;
        }
    }
}
