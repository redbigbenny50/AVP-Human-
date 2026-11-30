package com.human.client.render.block;

import com.human.common.gameplay.aquarium.AquariumTankBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Nov 2 - draws what lives in a lab aquarium tank: its fish swimming and its decorations scattered on the sand.
 * <p>
 * [stated] Nov 2: fish "swim around inside, animated", drawn "about 35% smaller" (65% size); decorations "small on the
 * bottom", the sandy floor "with the corals and kelp and such scattered around filling it". Only the tank's master
 * block draws, for the whole tank. Fish are display copies of each bucket's creature - never added to the world - kept
 * per tank and rebuilt only when the tank's fish change. Past 48 blocks nothing is drawn.
 * </p>
 */
public class AquariumTankRenderer implements BlockEntityRenderer<AquariumTankBlockEntity>, com.human.client.render.OversizedRender<AquariumTankBlockEntity> {

    /** [stated] Nov 2: "make mobs in the tank about 35% smaller". */
    public static final float FISH_SCALE = com.human.common.gameplay.aquarium.AquariumCreatures.TANK_SCALE;

    private static final float DECOR_SCALE = 0.45F;

    /**
     * [stated] Nov 28: "is it possible the larger tanks allow larger corals instead of the one block sized ones" - yes,
     * and "have other things grow too if they can". Decorations start at {@link #DECOR_SCALE} of a block in a one-block
     * tank and reach a full block once the tank is this many blocks in its smallest measure (height, width or depth -
     * so a tall thin tank's coral never pokes through its glass).
     */
    private static final int FULL_GROWN_AT = 10;

    /** The smallest tank (in its smallest measure) whose corals grow into reef structures. */
    private static final int REEF_MIN_TANK = 3;

    /** The largest size (in blocks) a decoration in this tank is drawn at: 0.45 in a 1-block tank, 1 at 10 and up. */
    private static float grownScale(AquariumTankBlockEntity tank) {
        int smallest = Math.min(tank.sizeY(), Math.min(tank.sizeX(), tank.sizeZ()));
        float grown = Math.min(1.0F, (smallest - 1) / (float) (FULL_GROWN_AT - 1));
        return DECOR_SCALE + (1.0F - DECOR_SCALE) * grown;
    }

    private static final double SAND_TOP = 5.0 / 16.0;

    private static final int VIEW_DISTANCE = 48;

    private final Map<AquariumTankBlockEntity, AquariumFishSwim> swims = new WeakHashMap<>();

    public AquariumTankRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(
        @NotNull AquariumTankBlockEntity tank,
        float partialTick,
        @NotNull PoseStack poseStack,
        @NotNull MultiBufferSource buffers,
        int packedLight,
        int packedOverlay
    ) {
        if (!tank.isMaster() || tank.getLevel() == null) {
            return;
        }

        var mc = Minecraft.getInstance();
        var eye = mc.gameRenderer.getMainCamera().getPosition();

        // Measured from the middle of the tank, not its corner block: tanks are up to 20 blocks across.
        var p = tank.getBlockPos();
        var middle = new Vec3(p.getX() + tank.sizeX() / 2.0, p.getY() + tank.sizeY() / 2.0, p.getZ() + tank.sizeZ() / 2.0);
        double reach = VIEW_DISTANCE + Math.max(tank.sizeX(), tank.sizeZ()) / 2.0;

        double distanceSqr = eye.distanceToSqr(middle);

        if (distanceSqr > reach * reach) {
            return;
        }

        double detailReach = REEF_DETAIL_DISTANCE + Math.max(tank.sizeX(), tank.sizeZ()) / 2.0;
        renderDecor(tank, poseStack, buffers, packedLight, distanceSqr <= detailReach * detailReach);
        renderFish(tank, partialTick, poseStack, buffers, packedLight);
    }

    // ---- decorations: each at a fixed scattered spot on the floor, stable per tank and slot

    /*
     * [stated] Nov 28: "we want the tanks to be as resource friendly as possible however you need to do it without
     * compromising aesthetics. coral should be able to get 3 blocks high and 3 blocks wide for structure coral. treat
     * it like an actual mini reef not just 1 block sections." So the floor is laid out ONCE per tank (and again only
     * when its decorations or its size change), not worked out again every frame: where each piece stands, how big it
     * is, and which corals grow into reef structures. A frame then only draws the finished list. Structures are given
     * room - none is put where it would stand inside another - so a reef is a few big corals with gaps between them,
     * which is both what a reef looks like and far less to draw than many small pieces packed together. A coral with no
     * room left for a structure stays a small single coral in the gaps, as undergrowth.
     */

    /** One thing to draw: a block scaled and turned, or a whole coral structure. */
    private record Piece(
        net.minecraft.world.level.block.state.BlockState state,
        double x,
        double y,
        double z,
        float turn,
        float sx,
        float sy,
        float sz,
        AquariumCoralStructures.Reef reef,
        AquariumCoralStructures.Shape shape
    ) {}

    private record Layout(
        long signature,
        java.util.List<Piece> pieces
    ) {}

    private final Map<AquariumTankBlockEntity, Layout> layouts = new WeakHashMap<>();

    /**
     * The largest a coral structure may be, in blocks, high or wide: in the smallest tank that grows them, and
     * full-grown.
     */
    private static final float REEF_SIZE_MIN = 0.9F, REEF_SIZE_MAX = 3.0F;

    /**
     * Structures stand at least this share of their combined half-widths apart (a little overlap of branches reads as a
     * reef).
     */
    private static final double REEF_SPACING = 0.85D;

    /** Beyond this distance a structure is drawn without its small corals and fans. */
    private static final double REEF_DETAIL_DISTANCE = 24.0D;

    private void renderDecor(AquariumTankBlockEntity tank, PoseStack poseStack, MultiBufferSource buffers, int light, boolean detail) {
        var decor = tank.decor();

        if (decor.isEmpty()) {
            layouts.remove(tank);
            return;
        }

        long signature = tank.sizeX() * 73856093L ^ tank.sizeY() * 19349663L ^ tank.sizeZ() * 83492791L ^ decor.size() * 2654435761L;

        for (int i = 0; i < decor.size(); i++) {
            signature = signature * 31L + System.identityHashCode(decor.get(i).getItem());
        }

        var layout = layouts.get(tank);

        if (layout == null || layout.signature() != signature) {
            layout = new Layout(signature, layOut(tank, decor));
            layouts.put(tank, layout);
        }

        var blocks = Minecraft.getInstance().getBlockRenderer();

        for (var piece : layout.pieces()) {
            if (piece.reef() != null) {
                AquariumCoralStructures.draw(
                    blocks,
                    piece.reef(),
                    piece.shape(),
                    piece.x(),
                    piece.y(),
                    piece.z(),
                    piece.turn(),
                    piece.sx(),
                    detail,
                    poseStack,
                    buffers,
                    light
                );
            } else {
                drawScaled(
                    blocks,
                    piece.state(),
                    piece.x(),
                    piece.y(),
                    piece.z(),
                    piece.turn(),
                    piece.sx(),
                    piece.sy(),
                    piece.sz(),
                    poseStack,
                    buffers,
                    light
                );
            }
        }
    }

    private static double keepInside(double value, double clear, double size) {
        var c = Math.min(clear, size / 2.0);
        return Math.max(c, Math.min(value, size - c));
    }

    /** Works out everything on the tank floor. Called when the tank's decorations or size change, not per frame. */
    private static java.util.List<Piece> layOut(AquariumTankBlockEntity tank, java.util.List<net.minecraft.world.item.ItemStack> decor) {
        var pieces = new java.util.ArrayList<Piece>();
        int sx = tank.sizeX(), sz = tank.sizeZ(), floor = sx * sz;
        int smallest = Math.min(tank.sizeY(), Math.min(sx, sz));
        double top = waterTop(tank);
        float grown = grownScale(tank);
        float reefGrowth = Math.max(0.0F, Math.min(1.0F, (smallest - REEF_MIN_TANK) / (float) (FULL_GROWN_AT - REEF_MIN_TANK)));
        // x, z, half-width of every structure placed so far
        var reefs = new java.util.ArrayList<double[]>();
        // corals that found no room for a structure: drawn afterwards as small single corals, where there is a gap
        var undergrowth = new java.util.ArrayList<Piece>();

        for (int i = 0; i < decor.size(); i++) {
            if (!(decor.get(i).getItem() instanceof BlockItem blockItem)) {
                continue;
            }

            long seed = tank.getBlockPos().asLong() * 31L + i * 7919L;
            var random = RandomSource.create(seed);
            int cell = i % floor;
            double x = (cell % sx) + 0.15 + random.nextDouble() * 0.7;
            double z = (cell / sx) + 0.15 + random.nextDouble() * 0.7;
            float turn = random.nextFloat() * 360.0F;
            // Each piece is somewhere between the small size and this tank's full growth, so a reef is not all one
            // size.
            float scale = DECOR_SCALE + (grown - DECOR_SCALE) * (0.5F + 0.5F * random.nextFloat());
            float grow = scale / DECOR_SCALE;
            var block = blockItem.getBlock();
            var stack = decor.get(i);

            // In a tank at least 3 blocks in every measure, a coral grows into a reef structure (tree, claw or
            // mushroom) of its own colour - up to 3 blocks high and 3 wide in a full-grown tank.
            var reef = smallest >= REEF_MIN_TANK ? AquariumCoralStructures.of(block) : null;

            if (reef != null) {
                var shape = AquariumCoralStructures.shape(seed);
                double size = (REEF_SIZE_MIN + (REEF_SIZE_MAX - REEF_SIZE_MIN) * reefGrowth) * (0.6 + 0.4 * random.nextFloat());
                int width = shape.reach() * 2 - 1;
                // ...never reaching the surface, and never wider than the tank
                size = Math.min(size, top - SAND_TOP - 0.3);
                double one = Math.min(size / shape.height(), Math.min(size, Math.min(sx, sz) - 0.2) / width);
                double half = one * width / 2.0;
                boolean placed = false;

                // Its own spot first, then a few others anywhere on the floor: a reef spreads out to fill the tank.
                for (int attempt = 0; attempt < 7 && !placed; attempt++) {
                    double rx = keepInside(attempt == 0 ? x : random.nextDouble() * sx, half, sx);
                    double rz = keepInside(attempt == 0 ? z : random.nextDouble() * sz, half, sz);
                    boolean free = true;

                    for (var other : reefs) {
                        double gap = (half + other[2]) * REEF_SPACING;
                        double dx = rx - other[0], dz = rz - other[1];

                        if (dx * dx + dz * dz < gap * gap) {
                            free = false;
                            break;
                        }
                    }

                    if (free) {
                        reefs.add(new double[] { rx, rz, half });
                        pieces.add(new Piece(null, rx, SAND_TOP, rz, turn, (float) one, 0.0F, 0.0F, reef, shape));
                        placed = true;
                    }
                }

                if (!placed) {
                    double keep = DECOR_SCALE * 0.5;
                    undergrowth.add(
                        new Piece(
                            block.defaultBlockState(),
                            keepInside(x, keep, sx),
                            SAND_TOP,
                            keepInside(z, keep, sz),
                            turn,
                            DECOR_SCALE,
                            DECOR_SCALE,
                            DECOR_SCALE,
                            null,
                            null
                        )
                    );
                }

                continue;
            }

            // A grown piece is kept clear of the glass.
            x = keepInside(x, scale * 0.5, sx);
            z = keepInside(z, scale * 0.5, sz);

            if (block == Blocks.KELP) {
                // A kelp stalk: a few kelp_plant segments capped with the kelp tip, never reaching the lid.
                // In a deep tank the stalk also grows taller: up to most of the way to the surface.
                int room = (int) ((top - SAND_TOP - 0.25) / scale);
                int wanted = 1 + random.nextInt(3) + (room > 4 ? (int) ((room - 4) * random.nextFloat() * 0.8F) : 0);
                int segments = Math.max(0, Math.min(wanted, room - 1));

                for (int k = 0; k <= segments; k++) {
                    var state = k < segments ? Blocks.KELP_PLANT.defaultBlockState() : Blocks.KELP.defaultBlockState();
                    pieces.add(new Piece(state, x, SAND_TOP + k * scale, z, turn, scale, scale, scale, null, null));
                }

                continue;
            }

            // [stated] Nov 2: "if you add a log or stone to the tank it makes rocky and wooden decorations".
            if (stack.is(net.minecraft.tags.ItemTags.LOGS)) {
                // Driftwood: a short length of the log lying on its side, its grain running along it.
                var state = block.defaultBlockState();
                if (state.hasProperty(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)) {
                    state = state.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X);
                }
                pieces.add(new Piece(state, x, SAND_TOP, z, turn, 0.55F * grow, 0.2F * grow, 0.2F * grow, null, null));
                continue;
            }

            if (stack.is(STONES) || stack.is(COBBLESTONES)) {
                // A pile of rocks: three stones of the block, of different sizes, leaning together.
                var state = block.defaultBlockState();
                float g = grow;
                pieces.add(new Piece(state, x, SAND_TOP, z, turn, 0.24F * g, 0.2F * g, 0.24F * g, null, null));
                pieces.add(
                    new Piece(state, x + 0.13 * g, SAND_TOP, z + 0.05 * g, turn + 25.0F, 0.17F * g, 0.14F * g, 0.17F * g, null, null)
                );
                pieces.add(
                    new Piece(state, x - 0.06 * g, SAND_TOP, z + 0.12 * g, turn + 50.0F, 0.13F * g, 0.1F * g, 0.13F * g, null, null)
                );
                continue;
            }

            pieces.add(new Piece(block.defaultBlockState(), x, SAND_TOP, z, turn, scale, scale, scale, null, null));
        }

        // Undergrowth only where it shows: a small coral standing inside a structure's trunk would be drawn for
        // nothing.
        // ...and never more than one for each block of floor: past that they only pile into each other.
        int shown = 0;

        for (var small : undergrowth) {
            if (shown >= floor) {
                break;
            }

            boolean hidden = false;

            for (var other : reefs) {
                double dx = small.x() - other[0], dz = small.z() - other[1];
                double core = other[2] * 0.35;

                if (dx * dx + dz * dz < core * core) {
                    hidden = true;
                    break;
                }
            }

            if (!hidden) {
                pieces.add(small);
                shown++;
            }
        }

        return java.util.List.copyOf(pieces);
    }

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> STONES = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ITEM,
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "stones")
    );

    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> COBBLESTONES = net.minecraft.tags.TagKey.create(
        net.minecraft.core.registries.Registries.ITEM,
        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("c", "cobblestones")
    );

    /** A block drawn resting on the sand, turned, and sized {@code sx x sy x sz} blocks. */
    private static void drawScaled(
        net.minecraft.client.renderer.block.BlockRenderDispatcher blocks,
        net.minecraft.world.level.block.state.BlockState state,
        double x,
        double y,
        double z,
        float turn,
        float sx,
        float sy,
        float sz,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light
    ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(turn));
        poseStack.scale(sx, sy, sz);
        poseStack.translate(-0.5, 0, -0.5);
        blocks.renderSingleBlock(state, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }

    // ---- fish: the shared swim, in the tank's water

    private void renderFish(AquariumTankBlockEntity tank, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        var fish = tank.fish();

        if (fish.isEmpty()) {
            swims.remove(tank);
            return;
        }

        double minX = 0.3, maxX = tank.sizeX() - 0.3, minZ = 0.3, maxZ = tank.sizeZ() - 0.3;
        double minY = SAND_TOP + 0.2, maxY = waterTop(tank) - 0.25;
        var swim = swims.get(tank);

        if (swim == null || !swim.matches(fish, minX, maxX, minY, maxY, minZ, maxZ)) {
            swim = new AquariumFishSwim(tank.getLevel(), fish, tank.getBlockPos().asLong(), minX, maxX, minY, maxY, minZ, maxZ);
            swims.put(tank, swim);
        }

        swim.render(tank.getLevel(), partialTick, poseStack, buffers, light);
    }

    private static double waterTop(AquariumTankBlockEntity tank) {
        return tank.sizeY() - 4.0 / 16.0; // just under the lid's light strip
    }

    @Override
    public boolean shouldRenderOffScreen(@NotNull AquariumTankBlockEntity tank) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB renderBox(AquariumTankBlockEntity tank) {
        var p = tank.getBlockPos();
        return new AABB(p.getX(), p.getY(), p.getZ(), p.getX() + tank.sizeX(), p.getY() + tank.sizeY(), p.getZ() + tank.sizeZ());
    }
}
