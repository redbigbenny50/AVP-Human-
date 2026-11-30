package com.human.client.render.block;

import com.human.HumanResources;
import com.human.common.gameplay.head.HumanHeadLook;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Nov 29 - one 64x64 skin per head look, painted from the same layers the living human is drawn with, in player-skin
 * layout: skin (tinted), the base (eye whites), eyes (tinted), hair (tinted) and the beard (in the hair colour, as on
 * the human). The human's head cubes use the player head's UVs (head at 0,0, hat layer at 32,0, checked in the marine,
 * colonist and W-Y geo), so the painted skin goes straight onto vanilla's player head model.
 * <p>
 * Painted once and kept: at most {@link #MAX_TEXTURES} looks at a time, the least recently drawn released first. Client
 * and render thread only.
 * </p>
 */
public final class HumanHeadTextures {

    private static final int MAX_TEXTURES = 128;

    private static final int SIZE = 64;

    private static final ResourceLocation BASE = HumanResources.entityTextureLocation("human/base");

    private static final ResourceLocation EYES = HumanResources.entityTextureLocation("human/generic/eyes/eyes");

    private static final Map<HumanHeadLook, ResourceLocation> TEXTURES = new LinkedHashMap<>(16, 0.75F, true) {

        @Override
        protected boolean removeEldestEntry(Map.Entry<HumanHeadLook, ResourceLocation> eldest) {
            if (size() <= MAX_TEXTURES) {
                return false;
            }

            Minecraft.getInstance().getTextureManager().release(eldest.getValue());
            return true;
        }
    };

    private static int next;

    private HumanHeadTextures() {}

    public static RenderType renderType(HumanHeadLook look) {
        // The same render type vanilla gives a player head.
        return RenderType.entityTranslucent(texture(look));
    }

    private static ResourceLocation texture(HumanHeadLook look) {
        var texture = TEXTURES.get(look);

        if (texture == null) {
            texture = paint(look);
            TEXTURES.put(look, texture);
        }

        return texture;
    }

    private static ResourceLocation paint(HumanHeadLook look) {
        var image = new NativeImage(SIZE, SIZE, true);
        var gender = look.male() ? "male" : "female";
        layer(image, HumanResources.entityTextureLocation("human/" + gender + "/skin/skin"), look.skinColor());
        layer(image, BASE, -1);
        layer(image, EYES, look.eyeColor());
        layer(image, HumanResources.entityTextureLocation("human/" + gender + "/hair/hair_" + look.hair()), look.hairColor());

        if (look.male() && look.beard() >= 0) {
            layer(image, HumanResources.entityTextureLocation("human/male/beard/beard_" + look.beard()), look.hairColor());
        }

        var location = HumanResources.location("dynamic/human_head_" + next++);
        Minecraft.getInstance().getTextureManager().register(location, new DynamicTexture(image));
        return location;
    }

    /** Paints one layer over the image, tinted by an RGB colour (-1 for none). A missing texture is skipped. */
    private static void layer(NativeImage target, ResourceLocation location, int tint) {
        var resource = Minecraft.getInstance().getResourceManager().getResource(location);

        if (resource.isEmpty()) {
            return;
        }

        try (var stream = resource.get().open(); var source = NativeImage.read(stream)) {
            if (source.getWidth() != SIZE || source.getHeight() != SIZE) {
                return;
            }

            var tintRed = tint == -1 ? 255 : tint >> 16 & 0xFF;
            var tintGreen = tint == -1 ? 255 : tint >> 8 & 0xFF;
            var tintBlue = tint == -1 ? 255 : tint & 0xFF;

            for (var y = 0; y < SIZE; y++) {
                for (var x = 0; x < SIZE; x++) {
                    var pixel = source.getPixelRGBA(x, y);
                    var alpha = FastColor.ABGR32.alpha(pixel);

                    if (alpha == 0) {
                        continue;
                    }

                    var red = FastColor.ABGR32.red(pixel) * tintRed / 255;
                    var green = FastColor.ABGR32.green(pixel) * tintGreen / 255;
                    var blue = FastColor.ABGR32.blue(pixel) * tintBlue / 255;

                    if (alpha < 255) {
                        // Over what is already painted.
                        var under = target.getPixelRGBA(x, y);
                        var underAlpha = FastColor.ABGR32.alpha(under);
                        var keep = 255 - alpha;
                        red = (red * alpha + FastColor.ABGR32.red(under) * keep) / 255;
                        green = (green * alpha + FastColor.ABGR32.green(under) * keep) / 255;
                        blue = (blue * alpha + FastColor.ABGR32.blue(under) * keep) / 255;
                        alpha = Math.min(255, alpha + underAlpha * keep / 255);
                    }

                    target.setPixelRGBA(x, y, FastColor.ABGR32.color(alpha, blue, green, red));
                }
            }
        } catch (java.io.IOException exception) {
            // A broken layer leaves the rest of the face.
        }
    }
}
