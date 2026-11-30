package com.human.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [stated] Nov 28: "when i want coral to grow i mean the coral structures that generate in coral reefs not just a
 * single block. if you can make smaller versions of those structures that would be ideal."
 * <p>
 * In a tank big enough, a coral decoration (a coral block, a coral or a coral fan, live or dead, of any mod that names
 * its blocks the vanilla way) is drawn as a small reef structure of its own colour: a coral tree, a coral claw or a
 * coral mushroom - the three shapes the game grows on a reef - built from that colour's coral block, with its corals on
 * top and its fans on the sides, as on a real reef. Which shape and how it branches is fixed per tank and slot, so a
 * structure never changes while you look at it.
 * </p>
 * <p>
 * Drawing only: nothing is placed in the world. Shapes are worked out once and kept; cells buried inside a structure
 * are not drawn. In a full-grown tank a structure is up to 3 blocks high and 3 wide; the tank renderer gives each one
 * room, so a tank holds a few big corals with gaps between them instead of many small ones packed together.
 * </p>
 */
final class AquariumCoralStructures {

    /** What a coral decoration is built from. */
    record Reef(
        BlockState body,
        @Nullable BlockState coral,
        @Nullable Block wallFan
    ) {}

    /** One structure: its blocks, and the corals and fans growing on it. All in whole cells from the base. */
    record Shape(
        int[][] cells,
        int[][] corals,
        int[][] fans,
        int height,
        int reach
    ) {}

    private static final Map<Block, Object> REEFS = new HashMap<>();

    private static final Object NOT_CORAL = new Object();

    private static final Map<Long, Shape> SHAPES = new HashMap<>();

    private static final Direction[] SIDES = { Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST };

    private AquariumCoralStructures() {}

    /** The reef a block grows into, or null when it is not a coral. */
    static @Nullable Reef of(Block block) {
        var known = REEFS.get(block);

        if (known == null) {
            var found = find(block);
            known = found == null ? NOT_CORAL : found;
            REEFS.put(block, known);
        }

        return known == NOT_CORAL ? null : (Reef) known;
    }

    private static @Nullable Reef find(Block block) {
        var id = BuiltInRegistries.BLOCK.getKey(block);
        var path = id.getPath();

        if (!path.contains("coral")) {
            return null;
        }

        // tube_coral_block, tube_coral, tube_coral_fan, tube_coral_wall_fan (and dead_...) all share "tube_coral".
        var base = path;

        for (var ending : new String[] { "_wall_fan", "_fan", "_block" }) {
            if (base.endsWith(ending)) {
                base = base.substring(0, base.length() - ending.length());
                break;
            }
        }

        if (!base.endsWith("coral")) {
            return null;
        }

        var body = lookup(id.getNamespace(), base + "_block");

        if (body == null) {
            return null;
        }

        var coral = lookup(id.getNamespace(), base);
        var wallFan = lookup(id.getNamespace(), base + "_wall_fan");

        if (wallFan != null && !wallFan.defaultBlockState().hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            wallFan = null;
        }

        return new Reef(body.defaultBlockState(), coral == null ? null : coral.defaultBlockState(), wallFan);
    }

    private static @Nullable Block lookup(String namespace, String path) {
        return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath(namespace, path)).orElse(null);
    }

    /** The structure for one tank slot. Stable: the same seed always gives the same structure. */
    static Shape shape(long seed) {
        var shape = SHAPES.get(seed);

        if (shape == null) {
            if (SHAPES.size() > 4096) {
                SHAPES.clear();
            }

            shape = build(RandomSource.create(seed));
            SHAPES.put(seed, shape);
        }

        return shape;
    }

    private static long key(int x, int y, int z) {
        return ((long) (x + 512) << 40) | ((long) (y + 512) << 20) | (z + 512);
    }

    private static Shape build(RandomSource random) {
        var cells = new ArrayList<int[]>();
        var taken = new HashSet<Long>();

        switch (random.nextInt(3)) {
            case 0 -> tree(random, cells, taken);
            case 1 -> claw(random, cells, taken);
            default -> mushroom(random, cells, taken);
        }

        var visible = new ArrayList<int[]>();
        var corals = new ArrayList<int[]>();
        var fans = new ArrayList<int[]>();
        int height = 1, reach = 0;

        for (var cell : cells) {
            int x = cell[0], y = cell[1], z = cell[2];
            height = Math.max(height, y + 1);
            reach = Math.max(reach, Math.max(Math.abs(x), Math.abs(z)));

            boolean above = taken.contains(key(x, y + 1, z));
            boolean buried = above && (y == 0 || taken.contains(key(x, y - 1, z)));

            for (var side : SIDES) {
                buried &= taken.contains(key(x + side.getStepX(), y, z + side.getStepZ()));
            }

            if (!buried) {
                visible.add(cell);
            }

            // As on a reef: a coral on about a quarter of the open tops, a fan on about a fifth of the open sides.
            if (!above && random.nextFloat() < 0.3F) {
                corals.add(new int[] { x, y + 1, z });
            }

            for (int s = 0; s < SIDES.length; s++) {
                var side = SIDES[s];

                if (!taken.contains(key(x + side.getStepX(), y, z + side.getStepZ())) && random.nextFloat() < 0.2F) {
                    fans.add(new int[] { x + side.getStepX(), y, z + side.getStepZ(), s });
                }
            }
        }

        // A coral or fan never sits where another block of the structure is, nor two in one place.
        var used = new HashSet<>(taken);
        corals.removeIf(c -> !used.add(key(c[0], c[1], c[2])));
        fans.removeIf(f -> !used.add(key(f[0], f[1], f[2])));

        for (var coral : corals) {
            height = Math.max(height, coral[1] + 1);
        }

        return new Shape(visible.toArray(new int[0][]), corals.toArray(new int[0][]), fans.toArray(new int[0][]), height, reach + 1);
    }

    private static void add(List<int[]> cells, Set<Long> taken, int x, int y, int z) {
        if (taken.add(key(x, y, z))) {
            cells.add(new int[] { x, y, z });
        }
    }

    /** The game's coral tree: a short trunk, then two to four arms that step outwards and climb. */
    private static void tree(RandomSource random, List<int[]> cells, Set<Long> taken) {
        int trunk = 1 + random.nextInt(3);

        for (int y = 0; y < trunk; y++) {
            add(cells, taken, 0, y, 0);
        }

        int arms = 2 + random.nextInt(3);
        int first = random.nextInt(4);

        for (int a = 0; a < arms; a++) {
            var side = SIDES[(first + a) % 4];
            int x = side.getStepX(), y = trunk - 1, z = side.getStepZ();
            int length = 2 + random.nextInt(4);
            int sinceOut = 0;

            for (int i = 0; i < length; i++) {
                add(cells, taken, x, y, z);
                sinceOut++;
                y++;

                if (i == 0 || (sinceOut >= 2 && random.nextFloat() < 0.25F)) {
                    x += side.getStepX();
                    z += side.getStepZ();
                    sinceOut = 0;
                }
            }
        }
    }

    /** The game's coral claw: arms that run out from the base, rise, and hook back over to one side. */
    private static void claw(RandomSource random, List<int[]> cells, Set<Long> taken) {
        add(cells, taken, 0, 0, 0);

        int facing = random.nextInt(4);
        var hook = SIDES[facing];
        int arms = 2 + random.nextInt(2);
        int[] order = { facing, (facing + 1) % 4, (facing + 3) % 4 };
        int skip = arms == 2 ? random.nextInt(3) : -1;

        for (int a = 0; a < order.length; a++) {
            if (a == skip) {
                continue;
            }

            var side = SIDES[order[a]];
            int x = side.getStepX(), y = 0, z = side.getStepZ();
            int out = side == hook ? 1 + random.nextInt(2) : 1;

            for (int i = 0; i < out; i++) {
                add(cells, taken, x, y, z);

                if (i < out - 1) {
                    x += side.getStepX();
                    z += side.getStepZ();
                }
            }

            int rise = 2 + random.nextInt(2);

            for (int i = 0; i < rise; i++) {
                y++;
                add(cells, taken, x, y, z);
            }

            int curl = 1 + random.nextInt(2);

            for (int i = 0; i < curl; i++) {
                x += hook.getStepX();
                z += hook.getStepZ();
                add(cells, taken, x, y, z);
            }
        }
    }

    /** The game's coral mushroom: a rounded cap, here on a short stalk. */
    private static void mushroom(RandomSource random, List<int[]> cells, Set<Long> taken) {
        int stalk = 1 + random.nextInt(2);

        for (int y = 0; y < stalk; y++) {
            add(cells, taken, 0, y, 0);
        }

        int rx = 1 + random.nextInt(2), rz = 1 + random.nextInt(2), ry = 1 + random.nextInt(2);

        for (int x = -rx; x <= rx; x++) {
            for (int z = -rz; z <= rz; z++) {
                for (int y = 0; y <= ry; y++) {
                    boolean edgeX = Math.abs(x) == rx, edgeZ = Math.abs(z) == rz, topLayer = y == ry;

                    // Rounded: no vertical corner columns on the big caps, no rim on the top layer.
                    if ((edgeX && edgeZ && (rx > 1 || rz > 1)) || (topLayer && (edgeX || edgeZ) && ry > 1)) {
                        continue;
                    }

                    // A cap is hollow underneath in the middle, like the game's.
                    if (y == 0 && !edgeX && !edgeZ && (x != 0 || z != 0) && random.nextFloat() < 0.5F) {
                        continue;
                    }

                    add(cells, taken, x, stalk + y, z);
                }
            }
        }
    }

    /** Draws a structure standing at {@code (x, y, z)}, turned, with each of its blocks {@code cell} of a block big. */
    static void draw(
        BlockRenderDispatcher blocks,
        Reef reef,
        Shape shape,
        double x,
        double y,
        double z,
        float turn,
        float cell,
        boolean detail,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light
    ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(turn));
        poseStack.scale(cell, cell, cell);
        // the base block is centred on the spot
        poseStack.translate(-0.5, 0, -0.5);

        for (var at : shape.cells()) {
            one(blocks, reef.body(), at, poseStack, buffers, light);
        }

        // From far away only the structure itself is drawn; its small corals and fans cannot be made out anyway.
        if (!detail) {
            poseStack.popPose();
            return;
        }

        if (reef.coral() != null) {
            for (var at : shape.corals()) {
                one(blocks, reef.coral(), at, poseStack, buffers, light);
            }
        }

        if (reef.wallFan() != null) {
            for (var at : shape.fans()) {
                var state = reef.wallFan().defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, SIDES[at[3]]);
                one(blocks, state, at, poseStack, buffers, light);
            }
        }

        poseStack.popPose();
    }

    private static void one(
        BlockRenderDispatcher blocks,
        BlockState state,
        int[] at,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light
    ) {
        poseStack.pushPose();
        poseStack.translate(at[0], at[1], at[2]);
        // renderSingleBlock draws the block's model only - a waterlogged coral's water is not drawn.
        blocks.renderSingleBlock(state, poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
