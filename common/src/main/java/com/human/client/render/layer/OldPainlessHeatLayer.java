package com.human.client.render.layer;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.AzRendererPipelineContext;
import com.blib.api.client.render.v1.item.pipeline.AzItemRendererPipelineContext;
import com.blib.api.client.render.v1.layer.AzRenderLayer;
import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.gun.GunHeat;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.UUID;

/** Adds a red-hot overlay to Old Painless's barrel assembly without tinting the receiver. */
public class OldPainlessHeatLayer implements AzRenderLayer<UUID, ItemStack> {

    private static final String BARREL_BONE = "gBarrel";

    private static final float VISIBLE_HEAT_THRESHOLD = 0.30F;

    @Override
    public void preRender(AzRendererPipelineContext<UUID, ItemStack> context) {}

    /**
     * Hand renders only: this layer runs on every render of the item, so without this a hot gun tinted its hotbar icon.
     * {@code AzItemRendererPipelineContext} already fixes its type arguments, so the instanceof takes none.
     */
    private static boolean isHandRender(AzRendererPipelineContext<UUID, ItemStack> context) {
        if (!(context instanceof AzItemRendererPipelineContext itemContext)) {
            return false;
        }

        return switch (itemContext.getTransformType()) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND ->
                true;
            default -> false;
        };
    }

    @Override
    public void render(AzRendererPipelineContext<UUID, ItemStack> context) {
        if (!isHandRender(context)) {
            return;
        }

        // The heat ceiling comes from the gun's own heat profile, not a constant here.
        var itemStack = context.animatable();

        if (!(itemStack.getItem() instanceof GunItem gunItem)) {
            return;
        }

        var heatProfile = gunItem.getGunConfig().heatProfile();

        if (heatProfile == null) {
            return;
        }

        var level = net.minecraft.client.Minecraft.getInstance().level;

        if (level == null) {
            return;
        }

        var heat = GunHeat.getHeatFraction(itemStack, heatProfile, level);
        if (heat <= VISIBLE_HEAT_THRESHOLD) {
            return;
        }

        var barrel = context.bakedModel().getBoneOrNull(BARREL_BONE);
        if (barrel == null) {
            return;
        }

        var overheated = GunHeat.isOverheated(itemStack, level);
        var intensity = overheated
            ? 1.0F
            : Math.min(1.0F, (heat - VISIBLE_HEAT_THRESHOLD) / (1.0F - VISIBLE_HEAT_THRESHOLD));
        // Start at the original texture color, then progressively remove green/blue.
        // The renderer's cutout path does not reliably honor translucent tint alpha.
        var green = 1.0F - 0.92F * intensity;
        var blue = 1.0F - intensity;
        var oldColor = context.renderColor();

        // Restore each bone's previous hidden state rather than un-hiding all: the model is shared by every render of
        // this item, and un-hiding the gFlash bones the prerender hid made them show on hotbar icons.
        var wasHidden = new HashMap<AzBone, Boolean>();
        context.bakedModel().getTopLevelBones().forEach(bone -> wasHidden.put(bone, bone.isHidden()));

        context.bakedModel().getTopLevelBones().forEach(bone -> bone.setHidden(bone != barrel));
        context.setRenderColor(FastColor.ARGB32.colorFromFloat(1.0F, 1.0F, green, blue));
        context.rendererPipeline().reRender(context);
        context.setRenderColor(oldColor);
        context.bakedModel().getTopLevelBones().forEach(bone -> bone.setHidden(wasHidden.getOrDefault(bone, false)));
    }

    @Override
    public void renderForBone(AzRendererPipelineContext context, AzBone bone) {}
}
