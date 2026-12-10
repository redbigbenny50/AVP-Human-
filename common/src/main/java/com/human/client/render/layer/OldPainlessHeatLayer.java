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

        // Only the barrel is re-drawn. It sits under root > gGun, not at the top level, and hiding a bone also hides
        // everything under it, so hiding the top-level bones hid the barrel too and the glow never showed. So: the
        // barrel's ancestors hide their own cubes but keep drawing children, every other branch hides, and the barrel
        // and its children keep their own state (the prerender hides the gFlash bones).
        // Each bone's previous state is restored afterwards: the model is shared by every render of this item, and
        // un-hiding the gFlash bones made them show on hotbar icons.
        var ancestors = new java.util.HashSet<AzBone>();
        for (var parent = barrel.getParent(); parent != null; parent = parent.getParent()) {
            ancestors.add(parent);
        }

        var saved = new HashMap<AzBone, boolean[]>();
        for (var top : context.bakedModel().getTopLevelBones()) {
            isolate(top, barrel, ancestors, saved);
        }

        context.setRenderColor(FastColor.ARGB32.colorFromFloat(1.0F, 1.0F, green, blue));
        context.rendererPipeline().reRender(context);
        context.setRenderColor(oldColor);

        saved.forEach((bone, state) -> {
            bone.setHidden(state[0]);
            bone.setChildrenHidden(state[1]);
        });
    }

    private static void isolate(AzBone bone, AzBone barrel, java.util.Set<AzBone> ancestors, java.util.Map<AzBone, boolean[]> saved) {
        if (bone == barrel) {
            return;
        }

        saved.put(bone, new boolean[] { bone.isHidden(), bone.isHidingChildren() });

        if (ancestors.contains(bone)) {
            bone.setHidden(true);
            bone.setChildrenHidden(false);

            for (var child : bone.getChildBones()) {
                isolate(child, barrel, ancestors, saved);
            }
        } else {
            bone.setHidden(true);
        }
    }

    @Override
    public void renderForBone(AzRendererPipelineContext context, AzBone bone) {}
}
