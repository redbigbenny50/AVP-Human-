package com.human.client.render.block;

import com.human.common.gameplay.block.cryo.CryotankBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Draws the frozen specimen inside a cryotank, asleep and centred in the tank's volume, scaled down if it had to be
 * squeezed in. The drawn mob is a client-only copy made from the saved data: never added to the world, never ticks, no
 * AI. One copy per tank, rebuilt only when the specimen changes.
 */
public class CryotankRenderer implements BlockEntityRenderer<CryotankBlockEntity>, com.human.client.render.OversizedRender<CryotankBlockEntity> {

    /** Room kept clear between the frozen pose and the glass on every side, in blocks. */
    private static final float GLASS_MARGIN = 0.12F;

    private record Cached(
        CompoundTag source,
        Entity entity
    ) {}

    private final Map<CryotankBlockEntity, Cached> cache = new WeakHashMap<>();

    /**
     * The world these caches were built in. Joining another world (or rejoining after changing resource packs) starts
     * them over, so a pack's new cryo_poses.json or a re-sized mob texture is picked up.
     */
    private static java.lang.ref.WeakReference<Object> cachedFor = new java.lang.ref.WeakReference<>(null);

    public CryotankRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
        @NotNull CryotankBlockEntity tank,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        if (!tank.isMaster() || !tank.hasSpecimen() || tank.getLevel() == null) {
            return;
        }

        // Weakly held: a strong reference kept the last world's whole client level in memory after leaving it.
        if (cachedFor.get() != tank.getLevel()) {
            cachedFor = new java.lang.ref.WeakReference<>(tank.getLevel());
            cache.clear();
            com.human.client.render.cryo.CryoPose.clear();
            com.human.client.render.cryo.FrostTextureScale.clear();
            com.human.client.render.cryo.VillagerHatMeta.clear();
            com.human.client.render.cryo.CryoIcon.clear();
        }

        var tag = tank.getSpecimen();
        var cached = cache.get(tank);

        // Every update the tank sends loads the specimen into a new tag object, so compare by content, not identity:
        // rebuilding the copy restarts its pose clip and the frozen mob visibly uncurls.
        if (cached != null && cached.source() != tag && tag != null && tag.equals(cached.source())) {
            cached = new Cached(tag, cached.entity());
            cache.put(tank, cached);
        }

        // A fresh copy starts its frozen pose from the bind pose and blends into the curl, which looks like uncurling.
        // So a
        // change to the same kind of mob loads the new data into the copy on display (its animator and held pose carry
        // on);
        // only a different mob builds a new copy.
        if (cached != null && cached.source() != tag && tag != null) {
            var shownType = cached.entity().getType();
            var incomingType = EntityType.by(tag).orElse(null);

            if (incomingType == shownType) {
                var shown = cached.entity();
                var keepX = shown.getX();
                var keepY = shown.getY();
                var keepZ = shown.getZ();
                shown.load(tag);
                // Loading puts its weapons back in its hands; a specimen is shown disarmed.
                com.human.client.render.cryo.CryoDisplay.disarm(shown);
                // The facing comes from the new data, so a specimen turned in its tank turns on screen (only the copy's
                // position is
                // kept).
                var keepYaw = shown.getYRot();
                shown.moveTo(keepX, keepY, keepZ, keepYaw, 0.0F);

                if (shown instanceof net.minecraft.world.entity.LivingEntity living) {
                    living.setYBodyRot(keepYaw);
                    living.yBodyRotO = keepYaw;
                    living.setYHeadRot(keepYaw);
                    living.yHeadRotO = keepYaw;
                }

                cached = new Cached(tag, shown);
                cache.put(tank, cached);
            }
        }

        if (cached == null || cached.source() != tag) {
            var made = EntityType.create(tag, tank.getLevel()).orElse(null);

            if (made == null) {
                return;
            }

            // Marked as a display copy: that is what gives it the frost overlay and holds it in its frozen pose.
            com.human.client.render.cryo.CryoDisplay.mark(made);
            // Shown disarmed: no weapons in hand, no banner (the saved specimen keeps them for thawing).
            com.human.client.render.cryo.CryoDisplay.disarm(made);

            // The copy loads with the position it was captured at, which may be far away; the shadow and name tag light
            // would come
            // from there. Put it at the tank's centre.
            var origin = tank.getBlockPos();
            made.moveTo(
                origin.getX() + tank.sizeX() / 2.0,
                origin.getY() + (tank.sizeY() - tank.specimenHeight() * tank.getScale()) / 2.0,
                origin.getZ() + tank.sizeZ() / 2.0,
                made.getYRot(),
                0.0F
            );

            // Loading restores yRot but not the body rotation, and the model turns by the body, so set body and head to
            // the saved
            // facing (which loading sets toward the player who loaded it).
            if (made instanceof net.minecraft.world.entity.LivingEntity living) {
                living.setYBodyRot(living.getYRot());
                living.yBodyRotO = living.getYRot();
                living.setYHeadRot(living.getYRot());
                living.yHeadRotO = living.getYRot();
            }

            made.setXRot(0.0F);

            cached = new Cached(tag, made);
            cache.put(tank, cached);
        }

        var entity = cached.entity();
        var scale = tank.getScale();

        // Centred in the tank's whole volume, using the size it was captured at (the copy's own box can differ for mobs
        // whose
        // size depends on live state).
        poseStack.pushPose();

        // The copy's size as the BLib renderer will draw it: its own scaleWidth/scaleHeight (applied before the turn,
        // as BLib
        // does) and the mob's scale attribute.
        var bodyYaw = entity instanceof net.minecraft.world.entity.LivingEntity living ? living.yBodyRot : entity.getYRot();
        var mobScale = entity instanceof net.minecraft.world.entity.LivingEntity living ? living.getScale() : 1.0F;
        var widthScale = 1.0F;
        var heightScale = 1.0F;

        if (
            Minecraft.getInstance()
                .getEntityRenderDispatcher()
                .getRenderer(entity) instanceof com.blib.api.client.render.v1.entity.AzEntityRenderer<?> azRenderer
        ) {
            @SuppressWarnings("unchecked")
            var typedRenderer = (com.blib.api.client.render.v1.entity.AzEntityRenderer<net.minecraft.world.entity.Entity>) azRenderer;
            widthScale = typedRenderer.config().scaleWidth(entity);
            heightScale = typedRenderer.config().scaleHeight(entity);
        }

        var turn = (float) Math.toRadians(180.0F - bodyYaw);

        // The fit and seating come from the posed model's measured box (CryoDisplay.bounds), not the hitbox: a curled
        // queen is
        // taller than her box and her pose does not begin at her feet. The specimen only shrinks further if it must to
        // fit
        // inside the glass. The server's fit check is CryoSpecimens.fitScale.
        var box = com.human.client.render.cryo.CryoDisplay.bounds(entity);
        var fitScale = scale;

        if (box != null) {
            var poseWidth = Math.max(box[3] - box[0], box[5] - box[2]) * widthScale * mobScale * scale;
            var poseHeight = (box[4] - box[1]) * heightScale * mobScale * scale;
            var roomAcross = Math.min(tank.sizeX(), tank.sizeZ()) - 2.0F * GLASS_MARGIN;
            var roomUp = tank.sizeY() - 2.0F * GLASS_MARGIN;
            var shrink = Math.min(1.0F, Math.min(roomAcross / Math.max(poseWidth, 1.0E-3F), roomUp / Math.max(poseHeight, 1.0E-3F)));

            fitScale = scale * shrink;
        }

        // A pose that names a centre bone (cryo_poses.json) puts that point in the middle of the tank; any other pose
        // puts the
        // middle of its measured box there; a mob not yet measured (first frame) falls back to the captured hitbox.
        var centre = com.human.client.render.cryo.CryoDisplay.centre(entity);

        if (centre == null && box != null) {
            centre = new org.joml.Vector3f((box[0] + box[3]) / 2.0F, (box[1] + box[4]) / 2.0F, (box[2] + box[5]) / 2.0F);
        }

        if (centre != null) {
            var offset = new org.joml.Vector3f(centre)
                .rotateY(turn)
                .mul(widthScale, heightScale, widthScale)
                .mul(mobScale);

            poseStack.translate(tank.sizeX() / 2.0, tank.sizeY() / 2.0, tank.sizeZ() / 2.0);
            poseStack.scale(fitScale, fitScale, fitScale);
            poseStack.translate(-offset.x, -offset.y, -offset.z);
        } else {
            poseStack.translate(tank.sizeX() / 2.0, (tank.sizeY() - tank.specimenHeight() * scale) / 2.0, tank.sizeZ() / 2.0);
            poseStack.scale(scale, scale, scale);
        }

        // No shadow: it would be cast on the tank floor from inside the glass, a dark smudge under a floating mob.
        var dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        dispatcher.setRenderShadow(false);

        try {
            dispatcher.render(entity, 0.0, 0.0, 0.0, 0.0F, 0.0F, poseStack, buffers, packedLight);
        } finally {
            // Back to true, as vanilla's InventoryScreen restores it: the shadow option is checked separately, so this
            // flag is
            // always true outside such a draw.
            dispatcher.setRenderShadow(true);
        }

        poseStack.popPose();
    }

    /** A big tank's specimen is drawn from the master, which may be off screen while the rest of the tank is not. */
    @Override
    public boolean shouldRenderOffScreen(@NotNull CryotankBlockEntity tank) {
        // Only the master draws anything, so only it needs to bypass culling.
        return tank.isMaster() && tank.hasSpecimen();
    }

    /** The specimen sits in the middle of a tank up to 15 x 15 and as tall as it is built. */
    @Override
    public net.minecraft.world.phys.AABB renderBox(@NotNull CryotankBlockEntity tank) {
        // Only the master draws; every other block keeps its one-block box, so a big tank is culled as tightly as ever.
        if (!tank.isMaster()) {
            return new net.minecraft.world.phys.AABB(tank.getBlockPos());
        }

        return new net.minecraft.world.phys.AABB(tank.getBlockPos()).inflate(16.0D, 4.0D, 16.0D).expandTowards(0.0D, 48.0D, 0.0D);
    }
}
