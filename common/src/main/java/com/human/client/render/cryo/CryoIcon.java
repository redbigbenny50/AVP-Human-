package com.human.client.render.cryo;

import com.human.Human;
import com.human.HumanResources;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * The Cryolink screen's specimen icons: the mob's own model drawn with a flat green copy of its texture, held on one
 * idle frame. Each mob gets its own flat texture (visible pixels green, clear pixels clear) so hat layers and fins keep
 * their cut-outs; zero-thickness planes are drawn, since some crests and dreadlocks are built from them. Only copies
 * the screen made itself are drawn this way.
 */
public final class CryoIcon {

    /** The flat colour: the screen's own bright phosphor green. */
    public static final ResourceLocation FLAT = HumanResources.location("textures/gui/cryo/specimen_flat.png");

    /** 0xAABBGGRR, as NativeImage stores it: the green 0x6EF58C, fully opaque. */
    private static final int GREEN_ABGR = 0xFF8CF56E;

    /**
     * Below this many visible pixels a texture is a layered mob's near-empty base (human/base has only its eyes), so
     * the whole model gets solid green instead. Real mob textures are far above this.
     */
    private static final int MIN_VISIBLE_PIXELS = 64;

    private static final Set<Entity> ICONS = Collections.newSetFromMap(new WeakHashMap<>());

    /** Original texture -> its flat-green twin. Built once per texture per session. */
    private static final Map<ResourceLocation, ResourceLocation> FLATTENED = new HashMap<>();

    private CryoIcon() {}

    public static void mark(Entity entity) {
        ICONS.add(entity);
    }

    public static boolean isIcon(Entity entity) {
        return !ICONS.isEmpty() && ICONS.contains(entity);
    }

    /** The flat-green twin of {@code original}, keeping its transparency. Falls back to plain {@link #FLAT}. */
    public static ResourceLocation flatFor(ResourceLocation original) {
        if (original == null) {
            return FLAT;
        }

        return FLATTENED.computeIfAbsent(original, CryoIcon::flatten);
    }

    private static ResourceLocation flatten(ResourceLocation original) {
        var minecraft = Minecraft.getInstance();
        var resource = minecraft.getResourceManager().getResource(original);

        if (resource.isEmpty()) {
            return FLAT;
        }

        try (var stream = resource.get().open(); var source = NativeImage.read(NativeImage.Format.RGBA, stream)) {
            var visible = 0;

            for (int y = 0; y < source.getHeight() && visible < MIN_VISIBLE_PIXELS; y++) {
                for (int x = 0; x < source.getWidth() && visible < MIN_VISIBLE_PIXELS; x++) {
                    if (source.getPixelRGBA(x, y) >>> 24 >= 26) {
                        visible++;
                    }
                }
            }

            // A layered mob's near-empty base: colour the whole model, not the few pixels the base happens to hold.
            if (visible < MIN_VISIBLE_PIXELS) {
                return FLAT;
            }

            var flat = new NativeImage(source.getWidth(), source.getHeight(), true);

            for (int y = 0; y < source.getHeight(); y++) {
                for (int x = 0; x < source.getWidth(); x++) {
                    var alpha = source.getPixelRGBA(x, y) >>> 24;
                    flat.setPixelRGBA(x, y, alpha < 26 ? 0 : GREEN_ABGR);
                }
            }

            var location = HumanResources.location("cryo_icon/" + original.getNamespace() + "/" + original.getPath());
            minecraft.getTextureManager().register(location, new DynamicTexture(flat));
            return location;
        } catch (Exception exception) {
            Human.LOGGER.warn("[Cryo] Could not build a flat icon texture from {}: {}", original, exception.toString());
            return FLAT;
        }
    }

    /** After a resource reload the twins are rebuilt from whatever textures are now in play. */
    public static void clear() {
        FLATTENED.clear();
    }
}
