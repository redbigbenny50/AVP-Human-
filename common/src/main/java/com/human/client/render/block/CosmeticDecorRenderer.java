package com.human.client.render.block;

import com.blib.api.client.model.v1.AzBone;
import com.blib.api.client.render.v1.block.AzBlockEntityRenderer;
import com.blib.api.client.render.v1.block.AzBlockEntityRendererConfig;
import com.human.HumanResources;
import com.human.common.gameplay.cosmetic.CosmeticBlockEntity;
import com.human.common.gameplay.cosmetic.CosmeticModelTables;
import com.human.common.gameplay.cosmetic.CosmeticSpecimenBlock;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Set;

/**
 * Every AzureLib cosmetic design (screens, LEDs, glowing crystals, see-through glass or a swappable interior): its
 * design's geo, its edition's skin with the {@code _glowmask}, and three per-bone rules -
 * <ul>
 * <li>the other factions' parts are hidden (one geo holds every faction's parts, [stated] Oct 31);</li>
 * <li>of the swappable interiors ({@code gContents...}), only the one in the block's CONTENTS state shows;</li>
 * <li>the {@code gGlass} group draws see-through on designs flagged translucent. Translucent geometry is drawn after
 * the cutout pass, so the contents behind the glass are already there when it blends over them.</li>
 * </ul>
 * BLib applies all of them every frame without touching the shared baked model.
 */
public class CosmeticDecorRenderer extends AzBlockEntityRenderer<CosmeticBlockEntity> implements com.human.client.render.OversizedRender<CosmeticBlockEntity> {

    public static final String GLASS_BONE = "gGlass";

    public CosmeticDecorRenderer() {
        super(config());
    }

    private static AzBlockEntityRendererConfig<CosmeticBlockEntity> config() {
        var builder = AzBlockEntityRendererConfig.<CosmeticBlockEntity>builder(
            decor -> HumanResources.blockGeoModelLocation("cosmetic/" + decor.block().design().id()),
            CosmeticDecorRenderer::texture
        ).addRenderLayer(new com.human.client.render.CosmeticGlowLayer<>());

        // Floor / ceiling mounts and the doors, lids and spinners (see CosmeticDecorModelRenderer).
        builder.setModelRenderer(
            (pipeline, layer) -> new CosmeticDecorModelRenderer(
                (com.blib.api.client.render.v1.block.pipeline.AzBlockEntityRendererPipeline<CosmeticBlockEntity>) pipeline,
                layer
            )
        );

        // ⚠ Never null for a non-glass bone: BLib's per-bone overrides must hand back the BASE render type there,
        // otherwise a previous bone's buffer can leak onto the next. entityCutout is the builder's own default.
        builder.setBoneRenderTypeOverrideProvider(CosmeticDecorRenderer::renderType);

        // ⚠ setBoneVisibilityFilter is only on the base builder, whose return type is the base builder - so it is
        // called
        // for its effect, and the block builder does the building.
        builder.setBoneVisibilityFilter(CosmeticDecorRenderer::hide);

        // BLib 0.3.12c - see-through parts of one piece (tank walls, a window over glass vials, a specimen jar's glass
        // over its liquid) are sorted back to front together, so glass behind glass blends instead of one pane hiding
        // the other. Only translucent geometry is held back; solid parts draw as before.
        builder.setTranslucencySorting(true);

        return builder.build();
    }

    /**
     * The model, then - for a weapon rack - each gun drawn on its mount with the game's own item rendering (FIXED, as
     * an item frame draws it), so AVP, TACZ and vanilla weapons each look exactly as their mod draws them. The guns get
     * the same turns as the model: facing about Y, then a floor/ceiling mount's X turn about the block middle.
     */
    @Override
    public void render(
        @org.jetbrains.annotations.NotNull CosmeticBlockEntity decor,
        float partialTick,
        @org.jetbrains.annotations.NotNull com.mojang.blaze3d.vertex.PoseStack poseStack,
        @org.jetbrains.annotations.NotNull net.minecraft.client.renderer.MultiBufferSource source,
        int packedLight,
        int packedOverlay
    ) {
        // Nov 2 - the armor on an armor stand, drawn before the baked-piece return below (the stand is baked).
        if (decor.block().design() == com.human.common.gameplay.cosmetic.CosmeticDesign.ARMOR_STAND) {
            renderStandArmor(decor, partialTick, poseStack, source, packedLight);
        }

        // Dec 6 - the plant in a specimen jar, drawn before the jar so its glass blends over it.
        if (decor.block().design() == com.human.common.gameplay.cosmetic.CosmeticDesign.SPECIMEN_JAR) {
            renderJarPlant(decor, poseStack, source, packedLight);
        }

        // Nov 2 - the old 2-wide aquarium's fish, drawn before the baked-piece return below (its glass may be baked).
        if (decor.block().design() == com.human.common.gameplay.cosmetic.CosmeticDesign.AQUATIC_TERRARIUM) {
            renderOldAquariumFish(decor, partialTick, poseStack, source, packedLight);
        }

        // A baked piece (a storage crate, say) has a block entity only for its contents: its model is in the chunk
        // mesh already, so there is nothing to draw here.
        if (!decor.block().design().animated()) {
            return;
        }

        // A big piece is drawn even when its own block's section is off screen (see shouldRenderOffScreen) - and
        // vanilla
        // and Fabric draw such pieces with no view check at all. So skip it here when it is wholly behind the camera:
        // a room full of big pieces then costs nothing while the player faces away from them.
        if (isBig(decor) && behindCamera(decor)) {
            return;
        }

        super.render(decor, partialTick, poseStack, source, packedLight, packedOverlay);

        // [stated] Nov 20 - "make the water like game water": vanilla's moving water over the painted water.
        renderWater(decor, poseStack, source, packedLight);

        // [stated] Nov 20 - the food cooking on the stove, lying on its burners as a campfire shows it.
        if (decor.block().design() == com.human.common.gameplay.cosmetic.CosmeticDesign.STOVE) {
            renderStoveFood(decor, poseStack, source, packedLight, packedOverlay);
        }

        if (decor.block().design() == com.human.common.gameplay.cosmetic.CosmeticDesign.WALL_DISPLAY_ARRAY) {
            renderWallMap(decor, poseStack, source);
        } else if (decor.block().design() == com.human.common.gameplay.cosmetic.CosmeticDesign.BRIEFING_TABLE) {
            renderTableMap(decor, poseStack, source);
        } else if (decor.isHolotable() && !decor.holoMap().isEmpty()) {
            renderHologram(decor, poseStack, source);
        }

        var mounts = CosmeticModelTables.SLOTS.get(decor.block().design().id());

        if (mounts == null || !decor.hasMounts()) {
            return;
        }

        // Items on racks and shelves are small: past 32 blocks they are not drawn (the rack or shelf itself still is).
        var eye = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();

        if (eye.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(decor.getBlockPos())) > 32 * 32) {
            return;
        }

        var state = decor.getBlockState();
        var itemRenderer = net.minecraft.client.Minecraft.getInstance().getItemRenderer();
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(
            com.mojang.math.Axis.YP.rotationDegrees(switch (state.getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.FACING)) {
                case SOUTH -> 180;
                case WEST -> 90;
                case EAST -> 270;
                default -> 0;
            })
        );

        if (state.hasProperty(com.human.common.gameplay.cosmetic.CosmeticBlock.MOUNT)) {
            var mount = state.getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.MOUNT);

            if (mount != com.human.common.gameplay.cosmetic.CosmeticMount.WALL) {
                poseStack.translate(0, 0.5, 0);
                poseStack.mulPose(
                    com.mojang.math.Axis.XP.rotationDegrees(mount == com.human.common.gameplay.cosmetic.CosmeticMount.FLOOR ? 90 : -90)
                );
                poseStack.translate(0, -0.5, 0);
            }
        }

        for (int i = 0; i < mounts.length; i++) {
            var stack = decor.getItem(i);

            if (stack.isEmpty()) {
                continue;
            }

            var m = mounts[i];
            poseStack.pushPose();

            if (!mountGun(decor, stack, m, itemRenderer, poseStack) && !standOnShelf(decor, stack, m, itemRenderer, poseStack)) {
                poseStack.translate(m[0] / 16F, m[1] / 16F, m[2] / 16F);
                poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(m[3]));
                poseStack.scale(m[4], m[4], m[4]);
            }

            itemRenderer.renderStatic(
                stack,
                net.minecraft.world.item.ItemDisplayContext.FIXED,
                packedLight,
                packedOverlay,
                poseStack,
                source,
                decor.getLevel(),
                (int) decor.getBlockPos().asLong() + i
            );
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    /**
     * [stated] Nov 2: one scale for every gun on a floor rack, so they keep their true sizes; too-long guns shrink to
     * fit.
     */
    private static final float FLOOR_RACK_SCALE = 0.6F;

    /** The wall rack's bays are long and low; guns lie along them at this scale, shrunk to the bay length if longer. */
    /** Largest size on an armory display case shelf (it is a wide, shallow bay, so most guns fit by height). */
    private static final float DISPLAY_SHELF_SCALE = 0.8F;

    private static final float WALL_RACK_SCALE = 0.5F;

    /** Wall-rack guns sit this many model pixels along the rack from their mount (his Nov 2 fit). */
    private static final float WALL_RACK_SHIFT = 1.0F;

    /**
     * Nov 2 - puts an avp_human gun on its mount from its own measured pose ({@link GunRackPoses}) instead of through
     * the gun's item-frame (FIXED) display transform. Those were authored per gun at a 45-degree diagonal with their
     * own offsets and scales - [stated] "mounting it sideways and overlapping", "the battle rifle mounts too low and
     * the pistol is huge". The FIXED transform the item renderer is about to apply is undone here exactly (vanilla
     * ItemTransform.apply: translate, rotate XYZ, scale - so scale back, rotate back, translate back), and the rest of
     * the item pipeline is accounted for: vanilla's -0.5 centring and BLib's +0.5 X/Z (useNewOffset) leave the model's
     * pixel space shifted 0.5 down, which the +0.5 below restores.
     *
     * @return false when this item has no rack pose, so the caller mounts it the old way
     */
    private static boolean mountGun(
        CosmeticBlockEntity decor,
        net.minecraft.world.item.ItemStack stack,
        float[] m,
        net.minecraft.client.renderer.entity.ItemRenderer itemRenderer,
        com.mojang.blaze3d.vertex.PoseStack poseStack
    ) {
        var design = decor.block().design();
        var wall = design == com.human.common.gameplay.cosmetic.CosmeticDesign.WALL_WEAPON_RACK;
        // Nov 2 - the armory locker's bays stand guns upright like the racks; the armory display case's shelves lay
        // them
        // flat, broadside to the glass. Both used to fall through to the item-frame transform (the 45-degree, per-gun
        // offset look): [stated] "armory display case weapons position oddly".
        var floor = design == com.human.common.gameplay.cosmetic.CosmeticDesign.VERTICAL_WEAPON_RACK
            || design == com.human.common.gameplay.cosmetic.CosmeticDesign.DUAL_WEAPON_RACK
            || design == com.human.common.gameplay.cosmetic.CosmeticDesign.MODULAR_WEAPON_RACK
            || design == com.human.common.gameplay.cosmetic.CosmeticDesign.ARMORY_LOCKER;
        var shelf = design == com.human.common.gameplay.cosmetic.CosmeticDesign.ARMORY_DISPLAY_CASE;

        if (!wall && !floor && !shelf) {
            return false;
        }

        var pose = GunRackPoses.of(stack.getItem(), floor);

        if (pose == null) {
            return false;
        }

        var e = pose.extent();
        var a = pose.anchor();
        var size = pose.size();
        float scale;

        // mount: {x, y, z, roll, scale, halfWidth, halfHeight}. Floor guns stand on the bay floor; wall guns sit
        // centred.
        // The size correction shrinks a gun's model first, then the bay fit works on the corrected length.
        if (floor) {
            poseStack.translate(m[0] / 16F, (m[1] - m[6]) / 16F, m[2] / 16F);
            scale = size * Math.min(FLOOR_RACK_SCALE, e[1] > 0 ? 2 * m[6] / (e[1] * size) : FLOOR_RACK_SCALE);
        } else if (shelf) {
            // A display shelf: lying flat, centred, kept 1 px in from each end AND inside the shelf's height, so long
            // guns
            // never reach the shelf above.
            poseStack.translate(m[0] / 16F, m[1] / 16F, m[2] / 16F);
            var fitWidth = e[0] > 0 ? (2 * m[5] - 2) / (e[0] * size) : DISPLAY_SHELF_SCALE;
            var fitHeight = e[1] > 0 ? (2 * m[6] - 1) / (e[1] * size) : DISPLAY_SHELF_SCALE;
            scale = size * Math.min(DISPLAY_SHELF_SCALE, Math.min(fitWidth, fitHeight));
        } else {
            // [stated] Nov 2: "shift the weapons to the right by 1 pixel to better fit them" - and long guns are kept 1
            // px
            // in from each end of their bay, so the shifted guns stay on the board in both bays.
            poseStack.translate((m[0] + WALL_RACK_SHIFT) / 16F, m[1] / 16F, m[2] / 16F);
            scale = size * Math.min(WALL_RACK_SCALE, e[0] > 0 ? (2 * m[5] - 2) / (e[0] * size) : WALL_RACK_SCALE);
        }

        poseStack.scale(scale, scale, scale);
        poseStack.translate(-a[0] / 16F, -a[1] / 16F, -a[2] / 16F);
        var r = pose.rotation();
        // JOML's Matrix3f takes COLUMNS: m00 m01 m02 is the first column
        var matrix = new org.joml.Matrix3f(r[0], r[3], r[6], r[1], r[4], r[7], r[2], r[5], r[8]);
        poseStack.mulPose(new org.joml.Quaternionf().setFromNormalized(matrix));
        poseStack.translate(0, 0.5F, 0);

        var fixed = itemRenderer.getModel(stack, decor.getLevel(), null, 0).getTransforms().fixed;

        if (fixed != null && fixed != net.minecraft.client.renderer.block.model.ItemTransform.NO_TRANSFORM) {
            var s = fixed.scale;
            poseStack.scale(s.x() != 0 ? 1 / s.x() : 1, s.y() != 0 ? 1 / s.y() : 1, s.z() != 0 ? 1 / s.z() : 1);
            var rot = fixed.rotation;
            poseStack.mulPose(
                new org.joml.Quaternionf()
                    .rotationXYZ((float) Math.toRadians(rot.x()), (float) Math.toRadians(rot.y()), (float) Math.toRadians(rot.z()))
                    .conjugate()
            );
            var t = fixed.translation;
            poseStack.translate(-t.x(), -t.y(), -t.z());
        }

        return true;
    }

    // ---- items standing on a shelf

    /** A block-shaped item may grow this much past the shelf's own item size, if its spot has the room. */
    private static final float SHELF_GROW = 1.5F;

    /** A hair above the shelf, in model pixels, so an item's underside never flickers against the board. */
    private static final float SHELF_LIFT = 0.02F;

    /**
     * Per item model: where it really is once drawn as FIXED, as {minX, maxX, minY, maxY} in blocks; EMPTY = unknown.
     */
    private static final java.util.Map<net.minecraft.client.resources.model.BakedModel, float[]> ITEM_BOUNDS =
        new java.util.WeakHashMap<>();

    private static final float[] NO_BOUNDS = new float[0];

    /**
     * Dec 7 - [stated] "is it possible for the shelfs to not have the items float so high or make them a bit larger so
     * they touch the shelf instead of just floating there" (a note block and a lectern hanging above a wall shelf).
     * <p>
     * A shelf spot was one fixed point and one fixed size, right only for an item that fills its whole 16 px picture. A
     * block-shaped item is drawn at half that, and many flat items leave empty rows under their picture, so both hung
     * in the air. Here the item's real outline is measured from its model, and the item is stood on the board: its
     * lowest point on the shelf's surface, centred on its spot. A small item may grow up to {@link #SHELF_GROW} times,
     * never past the spot's width or height.
     *
     * @return false when this is not a shelf or the item cannot be measured (it draws itself), so the caller places it
     *         the old way
     */
    private static boolean standOnShelf(
        CosmeticBlockEntity decor,
        net.minecraft.world.item.ItemStack stack,
        float[] m,
        net.minecraft.client.renderer.entity.ItemRenderer itemRenderer,
        com.mojang.blaze3d.vertex.PoseStack poseStack
    ) {
        var design = decor.block().design();

        if (
            design != com.human.common.gameplay.cosmetic.CosmeticDesign.WALL_SHELF
                && design != com.human.common.gameplay.cosmetic.CosmeticDesign.SHELVING_UNIT
                && design != com.human.common.gameplay.cosmetic.CosmeticDesign.SPECIMEN_SHELF
                && design != com.human.common.gameplay.cosmetic.CosmeticDesign.AMMO_GEAR_SHELF
        ) {
            return false;
        }

        var bounds = itemBounds(itemRenderer.getModel(stack, decor.getLevel(), null, 0));

        if (bounds.length == 0) {
            return false;
        }

        var width = bounds[1] - bounds[0];
        var height = bounds[3] - bounds[2];

        if (width <= 0 || height <= 0) {
            return false;
        }

        // The spot's item size puts a full 16 px picture's bottom edge on the board: that is where the surface is.
        var surface = m[1] - 8 * m[4];
        // mount: {x, y, z, roll, scale, halfWidth, halfHeight}; half a pixel of air at each side of the spot
        var fit = Math.min((2 * m[5] - 1) / 16F / width, 2 * m[6] / 16F / height);
        var scale = Math.min(m[4] * SHELF_GROW, fit);

        poseStack.translate(
            m[0] / 16F - (bounds[0] + bounds[1]) / 2 * scale,
            (surface + SHELF_LIFT) / 16F - bounds[2] * scale,
            m[2] / 16F
        );
        poseStack.scale(scale, scale, scale);
        return true;
    }

    /** Measures a model as the item renderer draws it for FIXED: the display transform, then its -0.5 centring. */
    private static float[] itemBounds(net.minecraft.client.resources.model.BakedModel model) {
        var known = ITEM_BOUNDS.get(model);

        if (known != null) {
            return known;
        }

        var bounds = NO_BOUNDS;

        if (!model.isCustomRenderer()) {
            var pose = new com.mojang.blaze3d.vertex.PoseStack();
            model.getTransforms().getTransform(net.minecraft.world.item.ItemDisplayContext.FIXED).apply(false, pose);
            pose.translate(-0.5F, -0.5F, -0.5F);

            var matrix = pose.last().pose();
            var random = net.minecraft.util.RandomSource.create(42L);
            var quads = new java.util.ArrayList<net.minecraft.client.renderer.block.model.BakedQuad>();

            for (var side : net.minecraft.core.Direction.values()) {
                random.setSeed(42L);
                quads.addAll(model.getQuads(null, side, random));
            }

            random.setSeed(42L);
            quads.addAll(model.getQuads(null, null, random));

            // A flat item's front and back are the whole 16 px square, empty rows and all; its thin edge faces follow
            // the picture itself, so those are what show where the picture really ends.
            var measured = measure(quads, matrix, !model.isGui3d());

            if (measured == null) {
                measured = measure(quads, matrix, false);
            }

            if (measured != null) {
                bounds = measured;
            }
        }

        ITEM_BOUNDS.put(model, bounds);
        return bounds;
    }

    private static float[] measure(
        java.util.List<net.minecraft.client.renderer.block.model.BakedQuad> quads,
        org.joml.Matrix4f matrix,
        boolean edgesOnly
    ) {
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        var point = new org.joml.Vector3f();
        var any = false;

        for (var quad : quads) {
            var face = quad.getDirection();

            if (edgesOnly && (face == net.minecraft.core.Direction.NORTH || face == net.minecraft.core.Direction.SOUTH)) {
                continue;
            }

            var data = quad.getVertices();
            var stride = data.length / 4;

            for (int v = 0; v < 4; v++) {
                point.set(
                    Float.intBitsToFloat(data[v * stride]),
                    Float.intBitsToFloat(data[v * stride + 1]),
                    Float.intBitsToFloat(data[v * stride + 2])
                );
                matrix.transformPosition(point);
                minX = Math.min(minX, point.x);
                maxX = Math.max(maxX, point.x);
                minY = Math.min(minY, point.y);
                maxY = Math.max(maxY, point.y);
                any = true;
            }
        }

        return any ? new float[] { minX, maxX, minY, maxY } : null;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Big pieces - the repo's established fix for models reaching past their own block (OversizedRender, Oct 15)
    // ------------------------------------------------------------------------------------------------------------

    /** A piece of four or more blocks: big enough to be cut off when only its own block's section is culled. */
    private static boolean isBig(CosmeticBlockEntity decor) {
        return decor.block().design().cells().length >= 4;
    }

    /** How far, in blocks, the piece reaches from its core in any direction - every facing and mount covered. */
    private static int reach(CosmeticBlockEntity decor) {
        var reach = 0;

        for (var cell : decor.block().design().cells()) {
            for (var offset : cell) {
                reach = Math.max(reach, Math.abs(offset));
            }
        }

        return reach;
    }

    /**
     * Big pieces stay drawn while any of them is in view, not only while their core block's section is (the same
     * approach as the crafter, quarry and big crates). Small pieces keep vanilla's cheap section culling.
     */
    @Override
    public boolean shouldRenderOffScreen(@NotNull CosmeticBlockEntity decor) {
        return isBig(decor);
    }

    /** Everything the piece can draw: its cells in any facing or mount, plus a block above for a map projection. */
    @Override
    public net.minecraft.world.phys.AABB renderBox(@NotNull CosmeticBlockEntity decor) {
        var reach = reach(decor);
        var box = new net.minecraft.world.phys.AABB(decor.getBlockPos()).inflate(reach);

        return decor.isHolotable() ? box.expandTowards(0.0D, 1.0D, 0.0D) : box;
    }

    /**
     * Wholly behind the camera: everything in view lies in front of the camera's plane, so this never hides a piece.
     */
    private static boolean behindCamera(CosmeticBlockEntity decor) {
        var camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera();
        var look = camera.getLookVector();
        var centre = net.minecraft.world.phys.Vec3.atCenterOf(decor.getBlockPos());
        var to = centre.subtract(camera.getPosition());
        var radius = reach(decor) + 1.75D;

        return to.x * look.x() + to.y * look.y() + to.z * look.z() < -radius;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Map displays - [stated] Oct 31: the holotable's 3D projection, and the flat map on the wall display and the
    // briefing table. Built for rooms with MANY of them: the per-column arrays are cached on the block entity and
    // rebuilt only when the map data changes (never per frame), half the columns are drawn past 24 blocks, and nothing
    // at all past 48.
    // ------------------------------------------------------------------------------------------------------------

    /**
     * The projector surface spans model x / z -6..22 (28 px), centred on 8; the projection starts at its top (12 px).
     */
    private static final float HOLO_SPAN = 28F, HOLO_CENTRE = 8F, HOLO_BASE = 12F, HOLO_MAX = 14F;

    /** Past this distance the projection is not drawn at all; past the half distance only every other column is. */
    private static final double HOLO_DRAW_DISTANCE_SQR = 48 * 48, HOLO_HALF_DETAIL_SQR = 24 * 24;

    /** The flat maps' square (model px): 24 px across. */
    private static final float WALL_MAP_HALF = 12F, WALL_MAP_BOTTOM = 4F, WALL_MAP_SIZE = 24F, WALL_SCREEN_Z = 3.9F;

    /** Squared distance from the camera, or -1 when too far to draw. */
    private static double viewDistanceSqr(CosmeticBlockEntity decor) {
        var camera = net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        var d = camera.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(decor.getBlockPos()));
        return d > HOLO_DRAW_DISTANCE_SQR ? -1 : d;
    }

    /** Rebuilds the cached arrays when the map data has changed since they were built. */
    private static void refreshCache(CosmeticBlockEntity decor) {
        if (decor.clientCacheVersion == decor.holoVersion && decor.clientShade != null) {
            return;
        }

        var n = CosmeticBlockEntity.HOLO;
        var shade = new float[n * n]; // flat maps: -1 = not drawn, 0..1 = land brightness, 2 = water
        var columns = new float[n * n]; // holotable: -1 = not drawn, else column height in px
        var map = !decor.holoMap().isEmpty();

        if (map) {
            var heights = decor.holoHeights();
            var kinds = decor.holoKinds();
            int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;

            for (int i = 0; i < heights.length; i++) {
                if (kinds[i] != 0 && heights[i] != CosmeticBlockEntity.UNKNOWN) {
                    min = Math.min(min, heights[i]);
                    max = Math.max(max, heights[i]);
                }
            }

            if (min == Integer.MAX_VALUE) {
                min = 0;
                max = 0;
            }

            var range = Math.max(1, max - min);

            for (int i = 0; i < shade.length; i++) {
                var h = heights[i] == CosmeticBlockEntity.UNKNOWN ? min : heights[i];
                var v = (h - min) / (float) range;
                shade[i] = kinds[i] == 0 ? -1F : kinds[i] == 2 ? 2F : v;
                columns[i] = kinds[i] == 0 ? -1F : 1F + v * (HOLO_MAX - 1F);
            }
        } else {
            if (decor.randomMap == null) {
                decor.randomMap = randomTerrain(decor.getBlockPos().asLong());
            }

            for (int i = 0; i < shade.length; i++) {
                var h = decor.randomMap[i] & 0xFF;
                shade[i] = h == 0 ? 2F : h / 255F;
                columns[i] = 1F + (h / 255F) * (HOLO_MAX - 1F);
            }
        }

        decor.clientShade = shade;
        decor.clientColumns = columns;
        decor.clientCacheVersion = decor.holoVersion;
    }

    /** Reused for every map cell (render thread only) - a fresh array per cell per frame was 4096 a display a frame. */
    private static final int[] COLOUR = new int[4];

    /**
     * The cell's colour into {@link #COLOUR}: water teal, land green brighter with height; grid lines a touch stronger.
     */
    private static int[] mapColour(float v, boolean gridLine) {
        if (v >= 2F) {
            COLOUR[0] = 15;
            COLOUR[1] = 90;
            COLOUR[2] = 85;
            COLOUR[3] = gridLine ? 140 : 110;
        } else {
            COLOUR[0] = 30;
            COLOUR[1] = 90 + (int) (v * 165);
            COLOUR[2] = 50 + (int) (v * 40);
            COLOUR[3] = gridLine ? 200 : 160;
        }

        return COLOUR;
    }

    /**
     * The holotable's projection: glowing translucent columns (vanilla's lightning render type: full-bright, additive,
     * no texture), one per sample, height relative to the map's lowest and highest points; a top face, and sides only
     * where the terrain steps down. Land bright green, water dim teal; unexplored columns are not drawn. It turns with
     * the emitter ring, about the table's centre.
     */
    private static void renderHologram(
        CosmeticBlockEntity decor,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source
    ) {
        var distance = viewDistanceSqr(decor);

        if (distance < 0) {
            return;
        }

        refreshCache(decor);
        var column = decor.clientColumns;
        var kinds = decor.holoKinds();
        var n = CosmeticBlockEntity.HOLO;
        var step = distance > HOLO_HALF_DETAIL_SQR ? 2 : 1;
        var state = decor.getBlockState();
        var buffer = source.getBuffer(net.minecraft.client.renderer.RenderType.lightning());
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(
            com.mojang.math.Axis.YP.rotationDegrees(switch (state.getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.FACING)) {
                case SOUTH -> 180;
                case WEST -> 90;
                case EAST -> 270;
                default -> 0;
            })
        );
        poseStack.translate(HOLO_CENTRE / 16F, HOLO_BASE / 16F, HOLO_CENTRE / 16F);
        poseStack.mulPose(com.mojang.math.Axis.YP.rotationDegrees(decor.spinAngle));
        var pose = poseStack.last();
        var cell = HOLO_SPAN / n / 16F * step;
        var half = HOLO_SPAN / 32F;

        for (int j = 0; j < n; j += step) {
            for (int i = 0; i < n; i += step) {
                var h = column[j * n + i];

                if (h < 0) {
                    continue;
                }

                var water = kinds[j * n + i] == 2;
                int r = water ? 20 : 40, g = water ? 150 : 255, b = water ? 140 : 90, a = water ? 70 : 110;
                float x0 = -half + i / (float) step * cell, x1 = x0 + cell, z0 = -half + j / (float) step * cell, z1 = z0 + cell, y = h
                    / 16F;

                quad(buffer, pose, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, r, g, b, a);

                // Sides only where the neighbour is lower (or off the map): a dimmer wall down to it.
                float west = i >= step ? Math.max(0, column[j * n + i - step]) / 16F : 0F;
                float east = i + step < n ? Math.max(0, column[j * n + i + step]) / 16F : 0F;
                float north = j >= step ? Math.max(0, column[(j - step) * n + i]) / 16F : 0F;
                float south = j + step < n ? Math.max(0, column[(j + step) * n + i]) / 16F : 0F;
                int side = a / 2;

                if (west < y)
                    quad(buffer, pose, x0, west, z0, x0, west, z1, x0, y, z1, x0, y, z0, r, g, b, side);
                if (east < y)
                    quad(buffer, pose, x1, east, z0, x1, y, z0, x1, y, z1, x1, east, z1, r, g, b, side);
                if (north < y)
                    quad(buffer, pose, x0, north, z0, x0, y, z0, x1, y, z0, x1, north, z0, r, g, b, side);
                if (south < y)
                    quad(buffer, pose, x0, south, z1, x1, south, z1, x1, y, z1, x0, y, z1, r, g, b, side);
            }
        }

        poseStack.popPose();
    }

    /**
     * The wall display's screen ([stated] Oct 31): the given map, or a random one of its own, flat on the screen face
     * (model z = 3.9 px, x -21..21 after the 3-wide centring). Read like a wall map: north on top, west on the left.
     * Dim grid side panels either side; a few blinking contacts on a random map.
     */
    private static void renderWallMap(
        CosmeticBlockEntity decor,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source
    ) {
        var distance = viewDistanceSqr(decor);

        if (distance < 0) {
            return;
        }

        refreshCache(decor);
        var shade = decor.clientShade;
        var n = CosmeticBlockEntity.HOLO;
        var step = distance > HOLO_HALF_DETAIL_SQR ? 2 : 1;
        var map = !decor.holoMap().isEmpty();
        var buffer = source.getBuffer(net.minecraft.client.renderer.RenderType.lightning());
        poseStack.pushPose();
        turnLikeTheModel(decor.getBlockState(), poseStack);
        var pose = poseStack.last();
        var cell = WALL_MAP_SIZE / n / 16F * step;
        var z = WALL_SCREEN_Z / 16F;

        // Viewed from the front (-Z), the viewer's left is +X: west (column 0) goes on the left, north (row 0) on top.
        for (int j = 0; j < n; j += step) {
            for (int i = 0; i < n; i += step) {
                var v = shade[j * n + i];

                if (v < 0) {
                    continue;
                }

                float x1 = (WALL_MAP_HALF - i * WALL_MAP_SIZE / n) / 16F, x0 = x1 - cell;
                float y1 = (WALL_MAP_BOTTOM + WALL_MAP_SIZE - j * WALL_MAP_SIZE / n) / 16F, y0 = y1 - cell;
                var c = mapColour(v, i % 8 == 0 || j % 8 == 0);
                quad(buffer, pose, x0, y0, z, x1, y0, z, x1, y1, z, x0, y1, z, c[0], c[1], c[2], c[3]);
            }
        }

        for (int sideSign = -1; sideSign <= 1; sideSign += 2) {
            float inner = sideSign * WALL_MAP_HALF / 16F, outer = sideSign * 20F / 16F;
            float lo = Math.min(inner, outer) + 0.03F, hi = Math.max(inner, outer) - 0.03F;

            for (int row = 0; row < 6; row++) {
                float y = (WALL_MAP_BOTTOM + 2 + row * 4) / 16F;
                quad(buffer, pose, lo, y, z, hi, y, z, hi, y + 0.02F, z, lo, y + 0.02F, z, 40, 160, 70, 90);
            }
        }

        if (!map) {
            var time = decor.getLevel() == null ? 0 : decor.getLevel().getGameTime();
            // Contact positions from a hash of the display's position - stable, and nothing allocated per frame.
            var seed = decor.getBlockPos().asLong() * 31L;

            for (int k = 0; k < 5; k++) {
                seed = seed * 6364136223846793005L + 1442695040888963407L;
                var fx = ((seed >>> 40) & 0xFFFF) / 65535F;
                seed = seed * 6364136223846793005L + 1442695040888963407L;
                var fy = ((seed >>> 40) & 0xFFFF) / 65535F;
                float cx = (WALL_MAP_HALF - 2 - fx * (WALL_MAP_SIZE - 4)) / 16F;
                float cy = (WALL_MAP_BOTTOM + 2 + fy * (WALL_MAP_SIZE - 4)) / 16F;

                if (((time / 10) + k) % 3 == 0) {
                    continue;
                }

                float d = 0.04F;
                int red = k % 2 == 0 ? 255 : 230, green = k % 2 == 0 ? 60 : 190;
                quad(
                    buffer,
                    pose,
                    cx - d,
                    cy - d,
                    z - 0.002F,
                    cx + d,
                    cy - d,
                    z - 0.002F,
                    cx + d,
                    cy + d,
                    z - 0.002F,
                    cx - d,
                    cy + d,
                    z - 0.002F,
                    red,
                    green,
                    40,
                    230
                );
            }
        }

        poseStack.popPose();
    }

    /**
     * The briefing table's screen top ([stated] Oct 31): the same map as the wall display, lying flat at y = 13.1 px
     * over the 24 px square centred on z = 8. Read from the front like a map on a table: north at the far side (+Z),
     * west on the left (+X).
     */
    private static void renderTableMap(
        CosmeticBlockEntity decor,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source
    ) {
        var distance = viewDistanceSqr(decor);

        if (distance < 0) {
            return;
        }

        refreshCache(decor);
        var shade = decor.clientShade;
        var n = CosmeticBlockEntity.HOLO;
        var step = distance > HOLO_HALF_DETAIL_SQR ? 2 : 1;
        var buffer = source.getBuffer(net.minecraft.client.renderer.RenderType.lightning());
        poseStack.pushPose();
        turnLikeTheModel(decor.getBlockState(), poseStack);
        var pose = poseStack.last();
        var cell = WALL_MAP_SIZE / n / 16F * step;
        var y = 13.1F / 16F;

        for (int j = 0; j < n; j += step) {
            for (int i = 0; i < n; i += step) {
                var v = shade[j * n + i];

                if (v < 0) {
                    continue;
                }

                float x1 = (12F - i * WALL_MAP_SIZE / n) / 16F, x0 = x1 - cell;
                float z1 = (20F - j * WALL_MAP_SIZE / n) / 16F, z0 = z1 - cell;
                var c = mapColour(v, i % 8 == 0 || j % 8 == 0);
                quad(buffer, pose, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0, c[0], c[1], c[2], c[3]);
            }
        }

        poseStack.popPose();
    }

    /** The same turns the model gets: facing about Y, then a floor/ceiling mount's X turn about the block middle. */
    private static void turnLikeTheModel(
        net.minecraft.world.level.block.state.BlockState state,
        com.mojang.blaze3d.vertex.PoseStack poseStack
    ) {
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(
            com.mojang.math.Axis.YP.rotationDegrees(switch (state.getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.FACING)) {
                case SOUTH -> 180;
                case WEST -> 90;
                case EAST -> 270;
                default -> 0;
            })
        );

        if (state.hasProperty(com.human.common.gameplay.cosmetic.CosmeticBlock.MOUNT)) {
            var mount = state.getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.MOUNT);

            if (mount != com.human.common.gameplay.cosmetic.CosmeticMount.WALL) {
                poseStack.translate(0, 0.5, 0);
                poseStack.mulPose(
                    com.mojang.math.Axis.XP.rotationDegrees(mount == com.human.common.gameplay.cosmetic.CosmeticMount.FLOOR ? 90 : -90)
                );
                poseStack.translate(0, -0.5, 0);
            }
        }
    }

    /** A random but stable tactical map: smoothed value noise, the lowest ground flooded as water (height 0). */
    private static byte[] randomTerrain(long seed) {
        var n = CosmeticBlockEntity.HOLO;
        var random = new java.util.Random(seed);
        var grid = 9;
        var corners = new float[grid * grid];

        for (int i = 0; i < corners.length; i++) {
            corners[i] = random.nextFloat();
        }

        var out = new byte[n * n];

        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                float gx = i * (grid - 1) / (float) n, gy = j * (grid - 1) / (float) n;
                int x0 = (int) gx, y0 = (int) gy;
                float fx = gx - x0, fy = gy - y0;
                fx = fx * fx * (3 - 2 * fx);
                fy = fy * fy * (3 - 2 * fy);
                float top = corners[y0 * grid + x0] * (1 - fx) + corners[y0 * grid + x0 + 1] * fx;
                float bottom = corners[(y0 + 1) * grid + x0] * (1 - fx) + corners[(y0 + 1) * grid + x0 + 1] * fx;
                var h = top * (1 - fy) + bottom * fy;
                out[j * n + i] = h < 0.35F ? 0 : (byte) Math.max(1, Math.min(255, (int) ((h - 0.35F) / 0.65F * 255)));
            }
        }

        return out;
    }

    /** One quad, emitted in both windings so it shows from either side whatever the render type culls. */
    private static void quad(
        com.mojang.blaze3d.vertex.VertexConsumer buffer,
        com.mojang.blaze3d.vertex.PoseStack.Pose pose,
        float ax,
        float ay,
        float az,
        float bx,
        float by,
        float bz,
        float cx,
        float cy,
        float cz,
        float dx,
        float dy,
        float dz,
        int r,
        int g,
        int b,
        int a
    ) {
        buffer.addVertex(pose, ax, ay, az).setColor(r, g, b, a);
        buffer.addVertex(pose, bx, by, bz).setColor(r, g, b, a);
        buffer.addVertex(pose, cx, cy, cz).setColor(r, g, b, a);
        buffer.addVertex(pose, dx, dy, dz).setColor(r, g, b, a);
        buffer.addVertex(pose, dx, dy, dz).setColor(r, g, b, a);
        buffer.addVertex(pose, cx, cy, cz).setColor(r, g, b, a);
        buffer.addVertex(pose, bx, by, bz).setColor(r, g, b, a);
        buffer.addVertex(pose, ax, ay, az).setColor(r, g, b, a);
    }

    private static ResourceLocation texture(CosmeticBlockEntity decor) {
        return HumanResources.blockTextureLocation("cosmetic/" + name(decor));
    }

    private static RenderType renderType(@Nullable CosmeticBlockEntity decor, AzBone bone) {
        if (decor == null) {
            return RenderType.entityCutout(HumanResources.blockTextureLocation("cosmetic/cosmetic_crafter"));
        }

        var texture = texture(decor);
        var glass = bone.getName().startsWith(GLASS_BONE) && decor.block().design().translucent();

        return glass ? RenderType.entityTranslucent(texture) : RenderType.entityCutout(texture);
    }

    private static boolean hide(AzBone bone, CosmeticBlockEntity decor) {
        var name = name(decor);
        var boneName = bone.getName();

        if (CosmeticModelTables.HIDDEN.getOrDefault(name, Set.of()).contains(boneName)) {
            return true;
        }

        // A shelf spot holding an item hides that spot's decoration ([stated] Oct 31: the item replaces it).
        var spots = CosmeticModelTables.SLOT_BONES.get(decor.block().design().id());

        if (spots != null) {
            for (int i = 0; i < spots.length; i++) {
                if (!decor.getItem(i).isEmpty()) {
                    for (var spotBone : spots[i]) {
                        if (spotBone.equals(boneName)) {
                            return true;
                        }
                    }
                }
            }
        }

        List<String> contents = CosmeticModelTables.CONTENTS.get(name);

        if (contents == null || !contents.contains(boneName)) {
            return false;
        }

        var state = decor.getBlockState();

        // Only the chosen interior shows; before the state is known, the default (first) one.
        var shown = state.getBlock() instanceof CosmeticSpecimenBlock specimen
            ? specimen.contents(state).bone()
            : contents.getFirst();

        return !boneName.equals(shown);
    }

    private static String name(CosmeticBlockEntity decor) {
        return BuiltInRegistries.BLOCK.getKey(decor.getBlockState().getBlock()).getPath();
    }

    // ---- the old aquarium's fish

    private final java.util.Map<CosmeticBlockEntity, AquariumFishSwim> oldAquariumSwims = new java.util.WeakHashMap<>();

    /**
     * The old aquarium's water, measured from aquatic_terrarium.geo.json (gGlass interior x -23..7, y 5..14, z -5..5
     * px). BLib mirrors model X (its second cell is at +X while the geometry runs to model -X), so in this pose it
     * spans x -7..23 px from the core block's centre. Shrunk a little so fish keep off the glass.
     */
    private void renderOldAquariumFish(
        CosmeticBlockEntity decor,
        float partialTick,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source,
        int light
    ) {
        var fish = decor.tankFish();

        if (fish.isEmpty() || decor.getLevel() == null) {
            oldAquariumSwims.remove(decor);
            return;
        }

        double minX = -7 / 16.0 + 0.12, maxX = 23 / 16.0 - 0.12;
        double minY = 5 / 16.0 + 0.1, maxY = 14 / 16.0 - 0.12;
        double minZ = -5 / 16.0 + 0.1, maxZ = 5 / 16.0 - 0.1;
        var swim = oldAquariumSwims.get(decor);

        if (swim == null || !swim.matches(fish, minX, maxX, minY, maxY, minZ, maxZ)) {
            swim = new AquariumFishSwim(decor.getLevel(), fish, decor.getBlockPos().asLong(), minX, maxX, minY, maxY, minZ, maxZ);
            oldAquariumSwims.put(decor, swim);
        }

        var state = decor.getBlockState();
        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(
            com.mojang.math.Axis.YP.rotationDegrees(switch (state.getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.FACING)) {
                case SOUTH -> 180;
                case WEST -> 90;
                case EAST -> 270;
                default -> 0;
            })
        );
        swim.render(decor.getLevel(), partialTick, poseStack, source, light);
        poseStack.popPose();
    }

    // ---- the stove's food (Nov 20)

    /** Each food flat on its burner plate, a little over a third of a block across, as vanilla's campfire draws it. */
    private static void renderStoveFood(
        CosmeticBlockEntity decor,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source,
        int light,
        int overlay
    ) {
        var itemRenderer = net.minecraft.client.Minecraft.getInstance().getItemRenderer();
        poseStack.pushPose();
        turnLikeTheModel(decor.getBlockState(), poseStack);

        for (int i = 0; i < CosmeticBlockEntity.STOVE_BURNERS; i++) {
            var food = decor.stoveFoodAt(i);

            if (food.isEmpty()) {
                continue;
            }

            var spot = CosmeticBlockEntity.STOVE_BURNER_SPOTS[i];
            poseStack.pushPose();
            poseStack.translate(spot[0] / 16F, (CosmeticBlockEntity.STOVE_HOB_TOP + 0.3F) / 16F, spot[1] / 16F);
            poseStack.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90));
            poseStack.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(i * 90));
            poseStack.scale(0.3F, 0.3F, 0.3F);
            itemRenderer.renderStatic(
                food,
                net.minecraft.world.item.ItemDisplayContext.FIXED,
                light,
                overlay,
                poseStack,
                source,
                decor.getLevel(),
                (int) decor.getBlockPos().asLong() + i
            );
            poseStack.popPose();
        }

        poseStack.popPose();
    }

    // ---- game water (Nov 20)

    /**
     * Where each piece's water is, in this pose's pixels (x0, y0, z0, x1, y1, z1): measured from the geo, with BLib's
     * mirrored model X (pose x = -geo x, as the old aquarium's fish use). The bottle and the tank are solid cubes, so
     * their water is drawn 0.02 px proud of them; the aquarium's sits just inside its glass.
     */
    private static final java.util.Map<com.human.common.gameplay.cosmetic.CosmeticDesign, float[]> WATER_BOXES = java.util.Map.of(
        // gBottle [-4, 11, -4] size [8, 5, 8]
        com.human.common.gameplay.cosmetic.CosmeticDesign.WATER_COOLER,
        new float[] { -4.02F, 10.98F, -4.02F, 4.02F, 16.02F, 4.02F },
        // gTank [-5, 20, -4] size [10, 10, 9]
        com.human.common.gameplay.cosmetic.CosmeticDesign.WATER_DISPENSER,
        new float[] { -5.02F, 19.98F, -4.02F, 5.02F, 30.02F, 5.02F },
        // gGlass interior [-23, 5, -5] size [30, 9, 10]; the surface sits a little under the lid
        com.human.common.gameplay.cosmetic.CosmeticDesign.AQUATIC_TERRARIUM,
        new float[] { -6.9F, 5.05F, -4.9F, 22.9F, 13.6F, 4.9F }
    );

    /** How opaque each piece's water is: solid over the cooler's bottle and the dispenser's tank, clear in the tank. */
    private static int waterAlpha(com.human.common.gameplay.cosmetic.CosmeticDesign design) {
        return design == com.human.common.gameplay.cosmetic.CosmeticDesign.AQUATIC_TERRARIUM ? 120 : 220;
    }

    private static final ResourceLocation WATER_STILL = ResourceLocation.withDefaultNamespace("block/water_still");

    /**
     * The water itself: vanilla's animated still-water sprite from the block atlas, tinted with the biome's water
     * colour as real water is, drawn translucent on all six sides. Nothing is drawn past 48 blocks.
     */
    private static void renderWater(
        CosmeticBlockEntity decor,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source,
        int light
    ) {
        var box = WATER_BOXES.get(decor.block().design());

        if (box == null || decor.getLevel() == null) {
            return;
        }

        var mc = net.minecraft.client.Minecraft.getInstance();

        if (
            mc.gameRenderer.getMainCamera().getPosition().distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(decor.getBlockPos())) > 48
                * 48
        ) {
            return;
        }

        var sprite = mc.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(WATER_STILL);
        var colour = net.minecraft.client.renderer.BiomeColors.getAverageWaterColor(decor.getLevel(), decor.getBlockPos());
        int r = colour >> 16 & 0xFF, g = colour >> 8 & 0xFF, b = colour & 0xFF, a = waterAlpha(decor.block().design());

        poseStack.pushPose();
        turnLikeTheModel(decor.getBlockState(), poseStack);
        var pose = poseStack.last();
        var buffer = source.getBuffer(RenderType.translucent());
        float x0 = box[0] / 16F, y0 = box[1] / 16F, z0 = box[2] / 16F, x1 = box[3] / 16F, y1 = box[4] / 16F, z1 = box[5] / 16F;

        // top, bottom, then the four sides - each face's texture spans its own size, one sprite per block
        waterFace(buffer, pose, sprite, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0, 0, 1, 0, x1 - x0, z1 - z0, r, g, b, a, light);
        waterFace(buffer, pose, sprite, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1, 0, -1, 0, x1 - x0, z1 - z0, r, g, b, a, light);
        waterFace(buffer, pose, sprite, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0, 0, 0, -1, x1 - x0, y1 - y0, r, g, b, a, light);
        waterFace(buffer, pose, sprite, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1, 0, 0, 1, x1 - x0, y1 - y0, r, g, b, a, light);
        waterFace(buffer, pose, sprite, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1, -1, 0, 0, z1 - z0, y1 - y0, r, g, b, a, light);
        waterFace(buffer, pose, sprite, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0, 1, 0, 0, z1 - z0, y1 - y0, r, g, b, a, light);
        poseStack.popPose();
    }

    /** One outward water face, corners anticlockwise from outside; UVs cover {@code w} x {@code h} blocks of sprite. */
    private static void waterFace(
        com.mojang.blaze3d.vertex.VertexConsumer buffer,
        com.mojang.blaze3d.vertex.PoseStack.Pose pose,
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite,
        float ax,
        float ay,
        float az,
        float bx,
        float by,
        float bz,
        float cx,
        float cy,
        float cz,
        float dx,
        float dy,
        float dz,
        float nx,
        float ny,
        float nz,
        float w,
        float h,
        int r,
        int g,
        int b,
        int a,
        int light
    ) {
        float u0 = sprite.getU0(), v0 = sprite.getV0();
        float u1 = u0 + (sprite.getU1() - u0) * Math.min(1F, w), v1 = v0 + (sprite.getV1() - v0) * Math.min(1F, h);
        buffer.addVertex(pose, ax, ay, az).setColor(r, g, b, a).setUv(u0, v0).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, bx, by, bz).setColor(r, g, b, a).setUv(u0, v1).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, cx, cy, cz).setColor(r, g, b, a).setUv(u1, v1).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, dx, dy, dz).setColor(r, g, b, a).setUv(u1, v0).setLight(light).setNormal(pose, nx, ny, nz);
    }

    // ---- the specimen jar's plant

    /** The jar's inside, in model pixels: 8 wide and deep about the block's middle, from the base's top to the lid. */
    private static final float JAR_FLOOR = 2.0F, JAR_ROOF = 13.0F, JAR_WIDTH = 8.0F;

    /** A little air between the plant and the glass. */
    private static final float JAR_MARGIN = 0.5F;

    /**
     * Dec 6 - the real plant, drawn with the game's own block model and shrunk to fit: [stated] "it can have larger
     * plants put inside too like two tall or even spore blossoms they just shrink to fit". A one-block plant is fitted
     * to the jar's width; a two-tall one to its height, both halves stacked; a hanging one (spore blossom, hanging
     * roots, vines) is hung from the lid instead of stood on the base.
     */
    private void renderJarPlant(
        CosmeticBlockEntity decor,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source,
        int packedLight
    ) {
        var held = decor.jarItem();

        if (held == null) {
            return;
        }

        var plant = com.human.common.gameplay.cosmetic.CosmeticJarPlants.plantOf(held);

        if (plant == null) {
            renderJarItem(decor, held, poseStack, source, packedLight);
            return;
        }

        var tall = com.human.common.gameplay.cosmetic.CosmeticJarPlants.isTall(plant);
        var room = JAR_ROOF - JAR_FLOOR - JAR_MARGIN * 2;
        var scale = Math.min((JAR_WIDTH - JAR_MARGIN * 2) / 16F, room / (tall ? 32F : 16F));
        var blocks = net.minecraft.client.Minecraft.getInstance().getBlockRenderer();
        var overlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        // Dec 7 - [stated] "items inside should be lit": the jar is a lit display, so what it holds is drawn at full
        // light.
        packedLight = JAR_LIGHT;

        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(
            com.mojang.math.Axis.YP.rotationDegrees(
                -decor.getBlockState().getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.FACING).toYRot()
            )
        );

        if (com.human.common.gameplay.cosmetic.CosmeticJarPlants.hangs(plant)) {
            // its block's top against the lid
            poseStack.translate(0, (JAR_ROOF - JAR_MARGIN) / 16F - scale, 0);
        } else {
            poseStack.translate(0, (JAR_FLOOR + 0.02F) / 16F, 0);
        }

        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5, 0, -0.5);
        blocks.renderSingleBlock(
            com.human.common.gameplay.cosmetic.CosmeticJarPlants.shown(plant, false),
            poseStack,
            source,
            packedLight,
            overlay
        );

        if (tall) {
            poseStack.translate(0, 1, 0);
            blocks.renderSingleBlock(
                com.human.common.gameplay.cosmetic.CosmeticJarPlants.shown(plant, true),
                poseStack,
                source,
                packedLight,
                overlay
            );
        }

        poseStack.popPose();
        flushJarContents(source);
    }

    /**
     * Dec 6 - an organic item (a bone, rotten flesh, royal jelly, a head), drawn as an item frame draws it: standing
     * upright in the middle of the jar, facing the jar's front. An item frame's item is half a block across; here it is
     * brought down to the jar's width less the margin, so it never touches the glass.
     */
    private void renderJarItem(
        CosmeticBlockEntity decor,
        net.minecraft.world.item.Item held,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source,
        int packedLight
    ) {
        var stack = new net.minecraft.world.item.ItemStack(held);
        var itemRenderer = net.minecraft.client.Minecraft.getInstance().getItemRenderer();
        // Dec 7 - FIXED draws a flat item a whole block across and a block-shaped one (a head, a jelly block) half a
        // block across; it is the item frame that halves both. The first version scaled as if FIXED were already
        // halved, so a flat item came out 14 px wide in an 8 px jar and stuck out through the glass on both sides.
        var blockShaped = itemRenderer.getModel(stack, decor.getLevel(), null, 0).isGui3d();
        var scale = (JAR_WIDTH - JAR_MARGIN * 2) / (blockShaped ? 8F : 16F);

        packedLight = JAR_LIGHT;
        poseStack.pushPose();
        poseStack.translate(0.5, (JAR_FLOOR + JAR_ROOF) / 2F / 16F, 0.5);
        poseStack.mulPose(
            com.mojang.math.Axis.YP.rotationDegrees(
                -decor.getBlockState().getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.FACING).toYRot()
            )
        );
        poseStack.scale(scale, scale, scale);
        itemRenderer.renderStatic(
            stack,
            net.minecraft.world.item.ItemDisplayContext.FIXED,
            packedLight,
            net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
            poseStack,
            source,
            decor.getLevel(),
            0
        );
        poseStack.popPose();
        flushJarContents(source);
    }

    /** Full light, block and sky: what the jar holds is on show. */
    private static final int JAR_LIGHT = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;

    /**
     * Dec 7 - DRAWS THE JAR'S CONTENTS NOW, BEFORE ITS GLASS.
     * <p>
     * [tester screenshots] a wither rose in a jar could not be seen at all, and only the parts of a jelly that stuck
     * out past the glass showed. Calling the contents first is not enough: a plant goes to the cutout block sheet and a
     * flat item to the translucent block sheet, and the game holds both of those back until every block entity has been
     * drawn. So the glass was drawn first, and the glass writes depth, and everything behind its front pane was thrown
     * away. Ending those sheets here puts the contents on screen first; the glass then blends over them.
     * <p>
     * Only the sheets a plant or an item can use are ended, and only for a jar that holds something.
     */
    private static void flushJarContents(net.minecraft.client.renderer.MultiBufferSource source) {
        var buffers = source instanceof net.minecraft.client.renderer.MultiBufferSource.BufferSource own
            ? own
            : net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource();

        buffers.endLastBatch();
        buffers.endBatch(net.minecraft.client.renderer.Sheets.solidBlockSheet());
        buffers.endBatch(net.minecraft.client.renderer.Sheets.cutoutBlockSheet());
        buffers.endBatch(net.minecraft.client.renderer.Sheets.translucentCullBlockSheet());
        buffers.endBatch(net.minecraft.client.renderer.Sheets.translucentItemSheet());
    }

    // ---- the armor stand's armor

    private static final net.minecraft.world.entity.EquipmentSlot[] STAND_SLOTS = {
        net.minecraft.world.entity.EquipmentSlot.HEAD,
        net.minecraft.world.entity.EquipmentSlot.CHEST,
        net.minecraft.world.entity.EquipmentSlot.LEGS,
        net.minecraft.world.entity.EquipmentSlot.FEET
    };

    /**
     * Each piece's fit to the mannequin, as {scaleX, scaleY, scaleZ, liftPx}.
     * <p>
     * Dec 6 - [stated] "armor pieces should display the same on our armor stands as vanilla" (after "the armor stands
     * we have as cosmetics shrink the helmet"). Every piece is drawn at its real size and in vanilla's own places:
     * boots and leggings 0-12 px, chestplate 12-24, helmet 24-32. Before this each piece was squeezed onto the smaller
     * mannequin (helmet 0.6, chestplate 0.75 tall, legs 0.93), so a set never looked like itself.
     * </p>
     * <p>
     * ⚠ The lift is a hair, not a fit: worn armor's top faces stand at exactly 25 px (24 + 1 of padding), which is
     * where the mannequin's torso and arms end (armor_stand.json), so without it those faces flicker through each
     * other. Every piece gets the same lift, so the set stays lined up.
     * </p>
     */
    private static final float STAND_LIFT = 0.02F;

    private static final float[][] STAND_FIT = {
        { 1.0F, 1.0F, 1.0F, STAND_LIFT },
        { 1.0F, 1.0F, 1.0F, STAND_LIFT },
        { 1.0F, 1.0F, 1.0F, STAND_LIFT },
        { 1.0F, 1.0F, 1.0F, STAND_LIFT }
    };

    /**
     * W-Y stands only: a chestplate's front face sits 3 px in front of the torso's centre (vanilla's worn-armor body, 4
     * deep plus 1 px each side), the same plane as the W-Y badge's front. 1.2 puts it at 3.6 px - 0.6 px clear.
     */
    private static final float WY_CHEST_DEPTH = 1.2F;

    /** One display armor stand per slot, per stand, each wearing only its own piece; rebuilt when the armor changes. */
    private final java.util.Map<CosmeticBlockEntity, net.minecraft.world.entity.decoration.ArmorStand[]> standDisplays =
        new java.util.WeakHashMap<>();

    private void renderStandArmor(
        CosmeticBlockEntity decor,
        float partialTick,
        com.mojang.blaze3d.vertex.PoseStack poseStack,
        net.minecraft.client.renderer.MultiBufferSource source,
        int light
    ) {
        if (decor.getLevel() == null || decor.allStandArmor().isEmpty()) {
            standDisplays.remove(decor);
            return;
        }

        var displays = standDisplays.computeIfAbsent(decor, $ -> new net.minecraft.world.entity.decoration.ArmorStand[STAND_SLOTS.length]);
        var mc = net.minecraft.client.Minecraft.getInstance();
        var dispatcher = mc.getEntityRenderDispatcher();
        var state = decor.getBlockState();

        poseStack.pushPose();
        poseStack.translate(0.5, 0, 0.5);
        poseStack.mulPose(
            com.mojang.math.Axis.YP.rotationDegrees(switch (state.getValue(com.human.common.gameplay.cosmetic.CosmeticBlock.FACING)) {
                case SOUTH -> 180;
                case WEST -> 90;
                case EAST -> 270;
                default -> 0;
            })
        );
        dispatcher.setRenderShadow(false);

        try {
            for (int i = 0; i < STAND_SLOTS.length; i++) {
                var piece = decor.standArmor(STAND_SLOTS[i]);

                if (piece.isEmpty()) {
                    continue;
                }

                var display = displays[i];

                if (
                    display == null || !net.minecraft.world.item.ItemStack.isSameItemSameComponents(
                        display.getItemBySlot(STAND_SLOTS[i]),
                        piece
                    )
                ) {
                    // invisible: the stand's own body is skipped, its armor layers are still drawn
                    display = new net.minecraft.world.entity.decoration.ArmorStand(
                        net.minecraft.world.entity.EntityType.ARMOR_STAND,
                        decor.getLevel()
                    );
                    display.setInvisible(true);
                    display.setNoBasePlate(true);
                    display.setItemSlot(STAND_SLOTS[i], piece.copy());
                    displays[i] = display;
                }

                // facing the stand's front (north in this frame)
                display.setYRot(180.0F);
                display.yRotO = 180.0F;
                display.yBodyRot = 180.0F;
                display.yBodyRotO = 180.0F;
                display.yHeadRot = 180.0F;
                display.yHeadRotO = 180.0F;

                var fit = STAND_FIT[i];
                var depth = fit[2];

                // Nov 7 - [stated] "the wy ones front pokes through some chest plates": the W-Y edition's chest badge
                // (wy_plate) stands 1 px proud of the torso, to exactly where a worn chestplate's front face sits, so
                // the two met in one plane. On that edition the chestplate is drawn deeper front-to-back, its front
                // about half a pixel clear of the badge. The other editions keep their exact fit.
                if (
                    STAND_SLOTS[i] == net.minecraft.world.entity.EquipmentSlot.CHEST
                        && decor.block().style() == com.human.common.gameplay.cosmetic.CosmeticStyle.WY
                ) {
                    depth *= WY_CHEST_DEPTH;
                }

                poseStack.pushPose();
                poseStack.translate(0, fit[3] / 16F, 0);
                poseStack.scale(fit[0], fit[1], depth);
                dispatcher.render(display, 0, 0, 0, 180.0F, partialTick, poseStack, source, light);
                poseStack.popPose();
            }
        } finally {
            dispatcher.setRenderShadow(mc.options.entityShadows().get());
            poseStack.popPose();
        }
    }
}
