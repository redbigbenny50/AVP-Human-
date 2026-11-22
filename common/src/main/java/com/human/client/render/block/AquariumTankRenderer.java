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

        if (eye.distanceToSqr(Vec3.atCenterOf(tank.getBlockPos())) > VIEW_DISTANCE * VIEW_DISTANCE) {
            return;
        }

        renderDecor(tank, poseStack, buffers, packedLight);
        renderFish(tank, partialTick, poseStack, buffers, packedLight);
    }

    // ---- decorations: each at a fixed scattered spot on the floor, stable per tank and slot

    private void renderDecor(AquariumTankBlockEntity tank, PoseStack poseStack, MultiBufferSource buffers, int light) {
        var decor = tank.decor();

        if (decor.isEmpty()) {
            return;
        }

        var blocks = Minecraft.getInstance().getBlockRenderer();
        int sx = tank.sizeX(), sz = tank.sizeZ(), floor = sx * sz;
        double top = waterTop(tank);

        for (int i = 0; i < decor.size(); i++) {
            if (!(decor.get(i).getItem() instanceof BlockItem blockItem)) {
                continue;
            }

            var random = RandomSource.create(tank.getBlockPos().asLong() * 31L + i * 7919L);
            int cell = i % floor;
            double x = (cell % sx) + 0.15 + random.nextDouble() * 0.7;
            double z = (cell / sx) + 0.15 + random.nextDouble() * 0.7;
            float turn = random.nextFloat() * 360.0F;
            var block = blockItem.getBlock();

            if (block == Blocks.KELP) {
                // A kelp stalk: a few kelp_plant segments capped with the kelp tip, never reaching the lid.
                int room = (int) ((top - SAND_TOP - 0.25) / DECOR_SCALE);
                int segments = Math.max(0, Math.min(1 + random.nextInt(3), room - 1));

                for (int k = 0; k <= segments; k++) {
                    var state = k < segments ? Blocks.KELP_PLANT.defaultBlockState() : Blocks.KELP.defaultBlockState();
                    drawBlock(blocks, state, x, SAND_TOP + k * DECOR_SCALE, z, turn, poseStack, buffers, light);
                }

                continue;
            }

            var stack = decor.get(i);

            // [stated] Nov 2: "if you add a log or stone to the tank it makes rocky and wooden decorations".
            if (stack.is(net.minecraft.tags.ItemTags.LOGS)) {
                // Driftwood: a short length of the log lying on its side, its grain running along it.
                var state = block.defaultBlockState();
                if (state.hasProperty(net.minecraft.world.level.block.RotatedPillarBlock.AXIS)) {
                    state = state.setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, net.minecraft.core.Direction.Axis.X);
                }
                drawScaled(blocks, state, x, SAND_TOP, z, turn, 0.55F, 0.2F, 0.2F, poseStack, buffers, light);
                continue;
            }

            if (stack.is(STONES) || stack.is(COBBLESTONES)) {
                // A pile of rocks: three stones of the block, of different sizes, leaning together.
                var state = block.defaultBlockState();
                drawScaled(blocks, state, x, SAND_TOP, z, turn, 0.24F, 0.2F, 0.24F, poseStack, buffers, light);
                drawScaled(blocks, state, x + 0.13, SAND_TOP, z + 0.05, turn + 25.0F, 0.17F, 0.14F, 0.17F, poseStack, buffers, light);
                drawScaled(blocks, state, x - 0.06, SAND_TOP, z + 0.12, turn + 50.0F, 0.13F, 0.1F, 0.13F, poseStack, buffers, light);
                continue;
            }

            drawBlock(blocks, block.defaultBlockState(), x, SAND_TOP, z, turn, poseStack, buffers, light);
        }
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

    private static void drawBlock(
        net.minecraft.client.renderer.block.BlockRenderDispatcher blocks,
        net.minecraft.world.level.block.state.BlockState state,
        double x,
        double y,
        double z,
        float turn,
        PoseStack poseStack,
        MultiBufferSource buffers,
        int light
    ) {
        poseStack.pushPose();
        poseStack.translate(x, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(turn));
        poseStack.scale(DECOR_SCALE, DECOR_SCALE, DECOR_SCALE);
        poseStack.translate(-0.5, 0, -0.5);
        // renderSingleBlock draws the block's model only - a waterlogged coral's water is not drawn.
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
