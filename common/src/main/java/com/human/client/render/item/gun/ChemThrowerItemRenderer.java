package com.human.client.render.item.gun;

import com.blib.api.client.render.v1.item.AzItemRenderer;
import com.blib.api.client.render.v1.item.AzItemRendererConfig;
import com.human.HumanResources;
import com.human.client.animation.item.ChemThrowerAnimator;
import com.human.client.render.layer.AzOverlayTextureLayer;
import com.human.common.gameplay.item.gun.chem.ChemThrowerReloading;
import com.human.common.gameplay.vapor.VaporKind;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * The chem thrower model with the player-arm rig and the canister skin of whatever vapor is loaded. BLib draws the arm
 * bones as the player's arms in first person and hides them elsewhere, as for the M42A3 and M4RA.
 * <p>
 * Each vapor's skin ({@code textures/item/chem_thrower/<skin>.png}) is transparent except the canister and is drawn as
 * an overlay; with no ammo no canister shows. During a reload it follows {@link ChemThrowerReloading#visibleTank}.
 * Animated only in the four hand views.
 */
public class ChemThrowerItemRenderer extends AzItemRenderer {

    private static final Map<VaporKind, ResourceLocation> SKINS = new EnumMap<>(VaporKind.class);

    private static final Map<VaporKind, Boolean> SKIN_EXISTS = new EnumMap<>(VaporKind.class);

    public ChemThrowerItemRenderer(String name) {
        super(
            AzItemRendererConfig.builder(HumanResources.itemGeoModelLocation(name), HumanResources.itemTextureLocation(name))
                .setAnimatorProvider(ChemThrowerAnimator::new)
                // Not a MuzzledGunItemRenderer (like the flamethrower), so it needs this line itself.
                .setShouldAnimateInContext(ChemThrowerItemRenderer::animatesInContext)
                .addRenderLayer(new AzOverlayTextureLayer<>(ChemThrowerItemRenderer::canisterSkin, false))
                .useNewOffset(true)
                .build()
        );
    }

    /**
     * Clips play in first person only. They are framed for the first-person camera (even the idle moves the gun), so in
     * third person they lifted the gun until the hand held the canister; the display transform is authored at rest.
     */
    private static boolean animatesInContext(ItemDisplayContext transformType) {
        return switch (transformType) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> true;
            default -> false;
        };
    }

    /** The loaded vapor's canister skin, or null (no overlay) for an unloaded gun or a vapor without one. */
    private static @Nullable ResourceLocation canisterSkin(ItemStack stack) {
        var level = Minecraft.getInstance().level;

        if (level == null) {
            return null;
        }

        // No ammo = no tank; the old tank stays on through remove and purge, the new one from insert.
        var kind = ChemThrowerReloading.visibleTank(stack, level);

        if (kind == null) {
            return null;
        }

        var location = SKINS.computeIfAbsent(kind, key -> HumanResources.location("textures/item/chem_thrower/" + skinName(key) + ".png"));
        var exists = SKIN_EXISTS.computeIfAbsent(
            kind,
            key -> Minecraft.getInstance().getResourceManager().getResource(location).isPresent()
        );

        return exists ? location : null;
    }

    /** The cryo skin is named for the cryomist it carries; the rest follow {@code <vapor>_tank}. */
    private static String skinName(VaporKind kind) {
        return kind == VaporKind.CRYO ? "cryomist_tank" : kind.id() + "_tank";
    }
}
