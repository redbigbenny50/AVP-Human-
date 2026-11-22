package com.human.client.render;

import com.human.common.gameplay.block.power.CableBlock;
import com.human.common.gameplay.item.WiringToolItem;
import com.human.common.gameplay.power.PowerParts;
import com.human.common.gameplay.power.grid.PowerGridExploreUtil;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [stated] Nov 13 - "highlighting wires to find breaks behind walls". While a wiring tool is in either hand, every
 * cable within {@value #SHOW_RADIUS} blocks is drawn as a wire trace with the depth test OFF, so it shows through
 * walls, floors and facades.
 * <ul>
 * <li>One colour per connected grid. A cut cable splits its grid in two, so the run changes colour at the break.</li>
 * <li>A cable that leads nowhere - its only arm (or none) goes to another cable, and it meets no block - is a dead end
 * and is boxed in RED. A cut leaves a red end on each side of the gap.</li>
 * </ul>
 * Grids are found with the server's own rules ({@link PowerGridExploreUtil#portsOpen},
 * {@link PowerGridExploreUtil#isConnectable} and the machine-part steps of {@link PowerParts}), so a battery or fuse
 * panel in the path joins the cables on its two sides just as it does on the server. A closed breaker splits the colour
 * too - which is what the grid really does.
 * <h2>COST</h2> Nothing unless a wiring tool is in hand. Then one bounded walk once a second (or after moving
 * {@value #MOVE_REFRESH} blocks), capped at {@value #MAX_NODES} positions, and a line batch per frame. Client only;
 * drawn from MixinLevelRenderer_CableHighlight.
 * <p>
 * The walk reaches {@value #WALK_RADIUS} blocks out - further than it draws - so two runs that join just out of sight
 * still show as one grid. Runs that only join further away than that show as two colours.
 * </p>
 */
public final class CableHighlightDisplay {

    private static final int SHOW_RADIUS = 24;

    private static final int WALK_RADIUS = 48;

    private static final int MAX_NODES = 16384;

    private static final int REFRESH_TICKS = 20;

    private static final int MOVE_REFRESH = 4;

    private static final Direction[] VALUES = Direction.values();

    /** One colour per grid, cycled. No red - red means a dead end. */
    private static final int[][] PALETTE = {
        { 60, 220, 255 },
        { 120, 255, 90 },
        { 255, 210, 40 },
        { 230, 100, 255 },
        { 80, 130, 255 },
        { 255, 150, 60 },
        { 40, 240, 180 },
        { 245, 245, 245 },
        { 190, 160, 255 },
        { 200, 255, 160 }
    };

    private static final int[] DEAD_END = { 255, 50, 50 };

    /** Cable position -> palette index, or -1 for a dead end. Only cables inside the show radius. */
    private static Map<BlockPos, Integer> shown = Map.of();

    private static long lastRefresh = Long.MIN_VALUE;

    private static BlockPos lastCentre = null;

    private static ClientLevel lastLevel = null;

    private CableHighlightDisplay() {}

    public static void render(Vec3 camera) {
        var minecraft = Minecraft.getInstance();
        var player = minecraft.player;
        var level = minecraft.level;

        if (player == null || level == null || !holdingTool(minecraft)) {
            if (lastCentre != null) {
                shown = Map.of();
                lastCentre = null;
                lastLevel = null;
            }

            return;
        }

        var centre = player.blockPosition();
        var now = level.getGameTime();

        if (
            level != lastLevel || lastCentre == null || now - lastRefresh >= REFRESH_TICKS || now < lastRefresh
                || !centre.closerThan(lastCentre, MOVE_REFRESH)
        ) {
            shown = scan(level, centre);
            lastRefresh = now;
            lastCentre = centre;
            lastLevel = level;
        }

        if (shown.isEmpty()) {
            return;
        }

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        RenderSystem.lineWidth(2.0F);

        var buffer = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        var poseStack = new PoseStack();

        for (var entry : shown.entrySet()) {
            var pos = entry.getKey();
            var index = entry.getValue();
            var colour = index < 0 ? DEAD_END : PALETTE[index % PALETTE.length];
            var state = level.getBlockState(pos);

            if (!(state.getBlock() instanceof CableBlock)) {
                continue;
            }

            var x = (float) (pos.getX() - camera.x);
            var y = (float) (pos.getY() - camera.y);
            var z = (float) (pos.getZ() - camera.z);

            // The cable's core, a little proud of the model so it reads against the cable itself.
            LevelRenderer.renderLineBox(
                poseStack,
                buffer,
                new AABB(x + 0.36D, y + 0.36D, z + 0.36D, x + 0.64D, y + 0.64D, z + 0.64D),
                colour[0] / 255.0F,
                colour[1] / 255.0F,
                colour[2] / 255.0F,
                0.95F
            );

            // Each arm, from the centre out to the face.
            for (var direction : VALUES) {
                if (state.getValue(CableBlock.PROPERTY_BY_DIRECTION.get(direction))) {
                    var normal = direction.getNormal();
                    line(
                        buffer,
                        x + 0.5F,
                        y + 0.5F,
                        z + 0.5F,
                        x + 0.5F + normal.getX() * 0.5F,
                        y + 0.5F + normal.getY() * 0.5F,
                        z + 0.5F + normal.getZ() * 0.5F,
                        colour
                    );
                }
            }

            // A dead end gets the whole block boxed, so it can be found from across a room.
            if (index < 0) {
                LevelRenderer.renderLineBox(
                    poseStack,
                    buffer,
                    new AABB(x + 0.04D, y + 0.04D, z + 0.04D, x + 0.96D, y + 0.96D, z + 0.96D),
                    1.0F,
                    0.2F,
                    0.2F,
                    1.0F
                );
            }
        }

        var mesh = buffer.build();

        if (mesh != null) {
            BufferUploader.drawWithShader(mesh);
        }

        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1.0F);
    }

    private static boolean holdingTool(Minecraft minecraft) {
        for (var hand : InteractionHand.values()) {
            if (minecraft.player.getItemInHand(hand).getItem() instanceof WiringToolItem) {
                return true;
            }
        }

        return false;
    }

    /**
     * Every cable in the show radius, coloured by grid. Walks outward from each unvisited cable, through machines and
     * stores, staying inside the walk radius.
     */
    private static Map<BlockPos, Integer> scan(ClientLevel level, BlockPos centre) {
        var cables = new ArrayList<BlockPos>();
        var cursor = new BlockPos.MutableBlockPos();

        for (var dx = -SHOW_RADIUS; dx <= SHOW_RADIUS; dx++) {
            for (var dz = -SHOW_RADIUS; dz <= SHOW_RADIUS; dz++) {
                if (!level.hasChunk((centre.getX() + dx) >> 4, (centre.getZ() + dz) >> 4)) {
                    continue;
                }

                for (var dy = -SHOW_RADIUS; dy <= SHOW_RADIUS; dy++) {
                    cursor.set(centre.getX() + dx, centre.getY() + dy, centre.getZ() + dz);

                    if (level.getBlockState(cursor).getBlock() instanceof CableBlock) {
                        cables.add(cursor.immutable());
                    }
                }
            }
        }

        if (cables.isEmpty()) {
            return Map.of();
        }

        var componentOf = new HashMap<BlockPos, Integer>();
        var components = new ArrayList<List<BlockPos>>();
        var budget = new int[] { MAX_NODES };

        for (var cable : cables) {
            if (componentOf.containsKey(cable)) {
                continue;
            }

            var id = components.size();
            var visited = walk(level, cable, centre, budget);
            var inView = new ArrayList<BlockPos>();

            for (var pos : visited) {
                if (!componentOf.containsKey(pos)) {
                    componentOf.put(pos, id);

                    if (within(pos, centre, SHOW_RADIUS) && level.getBlockState(pos).getBlock() instanceof CableBlock) {
                        inView.add(pos);
                    }
                }
            }

            components.add(inView);
        }

        // Biggest grid first, so the main run keeps the same colour from one refresh to the next.
        var order = new ArrayList<Integer>();

        for (var i = 0; i < components.size(); i++) {
            order.add(i);
        }

        order.sort(Comparator.comparingInt((Integer i) -> -components.get(i).size()).thenComparingLong(i -> {
            var first = components.get(i).isEmpty() ? BlockPos.ZERO : components.get(i).get(0);
            return first.asLong();
        }));

        var result = new HashMap<BlockPos, Integer>();
        var colour = 0;

        for (var index : order) {
            var members = components.get(index);

            if (members.isEmpty()) {
                continue;
            }

            for (var pos : members) {
                result.put(pos, isDeadEnd(level, pos) ? -1 : colour);
            }

            colour++;
        }

        return result;
    }

    /** One grid, as far as the walk radius and the node budget allow. */
    private static Set<BlockPos> walk(ClientLevel level, BlockPos start, BlockPos centre, int[] budget) {
        var visited = new HashSet<BlockPos>();
        var queue = new ArrayDeque<BlockPos>();

        visited.add(start);
        queue.add(start);

        while (!queue.isEmpty() && budget[0] > 0) {
            var current = queue.poll();
            budget[0]--;

            for (var next : neighbours(level, current)) {
                if (within(next, centre, WALK_RADIUS) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }

        return visited;
    }

    /** Inside the cube of this radius around the centre. */
    private static boolean within(BlockPos pos, BlockPos centre, int radius) {
        return Math.abs(pos.getX() - centre.getX()) <= radius && Math.abs(pos.getY() - centre.getY()) <= radius
            && Math.abs(pos.getZ() - centre.getZ()) <= radius;
    }

    /** The same steps the server's grid walk takes - faces, then a bigger machine's parts. */
    private static List<BlockPos> neighbours(ClientLevel level, BlockPos current) {
        var out = new ArrayList<BlockPos>(6);

        for (var direction : VALUES) {
            if (!PowerGridExploreUtil.portsOpen(level, current, direction)) {
                continue;
            }

            var next = current.relative(direction);

            if (PowerGridExploreUtil.isConnectable(level, next)) {
                out.add(next);
                continue;
            }

            var core = PowerParts.coreThrough(level, next, direction.getOpposite());

            if (core != null) {
                out.add(core);
            }
        }

        PowerParts.cableLinks(level, current, outside -> {
            if (PowerGridExploreUtil.isConnectable(level, outside)) {
                out.add(outside);
            }
        }, ignored -> {});

        return out;
    }

    /**
     * A cable that meets no block (not ported) and reaches at most one other cable. The end of a run that stops in the
     * air - or in a wall, where someone cut it.
     */
    private static boolean isDeadEnd(ClientLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);

        if (!(state.getBlock() instanceof CableBlock) || state.getValue(CableBlock.PORTED)) {
            return false;
        }

        return neighbours(level, pos).size() <= 1;
    }

    private static void line(BufferBuilder buffer, float x0, float y0, float z0, float x1, float y1, float z1, int[] colour) {
        var nx = x1 - x0;
        var ny = y1 - y0;
        var nz = z1 - z0;
        var length = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);

        if (length <= 0.0F) {
            return;
        }

        nx /= length;
        ny /= length;
        nz /= length;
        buffer.addVertex(x0, y0, z0).setColor(colour[0], colour[1], colour[2], 240).setNormal(nx, ny, nz);
        buffer.addVertex(x1, y1, z1).setColor(colour[0], colour[1], colour[2], 240).setNormal(nx, ny, nz);
    }
}
