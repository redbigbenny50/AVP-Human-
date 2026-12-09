package com.human.client.render.block;

import com.human.common.gameplay.aquarium.AquariumCreatures;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Creatures swimming inside a box of water, shared by the lab aquarium tank and the old 2-wide aquarium. Each is a
 * display copy of its item's mob (never added to the world), drawn at its tank scale, wandering between random points.
 * A long creature keeps its body inside the glass (it swims in a box inset by half its length) and turns more slowly.
 * <p>
 * The box is in the caller's pose space, in blocks. A swim is rebuilt only when its creatures or its box change.
 */
public final class AquariumFishSwim {

    private static final double SWIM_SPEED = 0.55; // blocks per second

    private final List<ItemStack> source;

    private final double minX, maxX, minY, maxY, minZ, maxZ;

    private final List<Fish> fish = new ArrayList<>();

    private final RandomSource random;

    private long lastNanos = System.nanoTime();

    public AquariumFishSwim(
        Level level,
        List<ItemStack> stacks,
        long seed,
        double minX,
        double maxX,
        double minY,
        double maxY,
        double minZ,
        double maxZ
    ) {
        this.source = new ArrayList<>(stacks);
        this.minX = minX;
        this.maxX = Math.max(minX, maxX);
        this.minY = minY;
        this.maxY = Math.max(minY, maxY);
        this.minZ = minZ;
        this.maxZ = Math.max(minZ, maxZ);
        this.random = RandomSource.create(seed);

        for (var stack : stacks) {
            var f = new Fish(AquariumCreatures.createDisplay(level, stack));
            f.fit(this.minX, this.maxX, this.minY, this.maxY, this.minZ, this.maxZ);
            f.x = lerp(f.minX, f.maxX);
            f.y = lerp(f.minY, f.maxY);
            f.z = lerp(f.minZ, f.maxZ);
            f.yaw = random.nextFloat() * 360.0F;
            pickTarget(f);
            fish.add(f);
        }
    }

    /** True when this swim still shows exactly these creatures in this box. */
    public boolean matches(List<ItemStack> stacks, double minX, double maxX, double minY, double maxY, double minZ, double maxZ) {
        if (
            stacks.size() != source.size() || minX != this.minX || minZ != this.minZ || minY != this.minY
                || Math.max(minX, maxX) != this.maxX || Math.max(minY, maxY) != this.maxY || Math.max(minZ, maxZ) != this.maxZ
        ) {
            return false;
        }

        for (int i = 0; i < stacks.size(); i++) {
            if (!ItemStack.isSameItemSameComponents(stacks.get(i), source.get(i))) {
                return false;
            }
        }

        return true;
    }

    /** Moves every creature on and draws it, in the current pose. */
    public void render(Level level, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        var dispatcher = mc.getEntityRenderDispatcher();
        var now = System.nanoTime();
        var dt = Math.min(0.1, (now - lastNanos) / 1.0e9);
        lastNanos = now;
        var ticks = (int) level.getGameTime();

        dispatcher.setRenderShadow(false);

        try {
            for (var f : fish) {
                step(f, dt);

                if (f.entity == null) {
                    continue;
                }

                f.entity.tickCount = ticks;
                f.entity.setYRot(f.yaw);
                f.entity.yRotO = f.yaw;

                if (f.entity instanceof LivingEntity living) {
                    living.yBodyRot = f.yaw;
                    living.yBodyRotO = f.yaw;
                    living.yHeadRot = f.yaw;
                    living.yHeadRotO = f.yaw;
                }

                poseStack.pushPose();
                poseStack.translate(f.x, f.y, f.z);
                poseStack.scale(f.scale, f.scale, f.scale);
                dispatcher.render(f.entity, 0, 0, 0, f.yaw, partialTick, poseStack, buffers, light);
                poseStack.popPose();
            }
        } finally {
            // The level renderer sets this from the player's option every frame; restore that value afterwards.
            dispatcher.setRenderShadow(mc.options.entityShadows().get());
        }
    }

    private double lerp(double a, double b) {
        return a + random.nextDouble() * (b - a);
    }

    private void pickTarget(Fish f) {
        f.tx = lerp(f.minX, f.maxX);
        f.ty = lerp(f.minY, f.maxY);
        f.tz = lerp(f.minZ, f.maxZ);
    }

    private void step(Fish f, double dt) {
        double dx = f.tx - f.x, dy = f.ty - f.y, dz = f.tz - f.z, dist = Math.sqrt(dx * dx + dy * dy + dz * dz);

        if (dist < 0.06) {
            pickTarget(f);
            return;
        }

        double move = Math.min(dist, SWIM_SPEED * dt);
        f.x += dx / dist * move;
        f.y += dy / dist * move;
        f.z += dz / dist * move;
        // Minecraft yaw: 0 faces +Z, turning toward -X
        float want = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;

        // Too long to turn across the tank: it faces along the long side and flips at once, so no turn sweeps through
        // the glass.
        if (f.lockedAxis == Fish.ALONG_X) {
            f.yaw = dx >= 0 ? -90.0F : 90.0F;
        } else if (f.lockedAxis == Fish.ALONG_Z) {
            f.yaw = dz >= 0 ? 0.0F : 180.0F;
        } else {
            f.yaw = Mth.approachDegrees(f.yaw, want, (float) (f.turnRate * dt));
        }
    }

    private static final class Fish {

        final Entity entity;

        /** How much smaller it is drawn. */
        final float scale;

        /** Degrees per second: 240 for a small fish, slower for a long one. */
        final double turnRate;

        double x, y, z, tx, ty, tz;

        /** Where its centre may go: the tank's box, inset so the whole body stays inside. */
        double minX, maxX, minY, maxY, minZ, maxZ;

        float yaw;

        static final int FREE = 0, ALONG_X = 1, ALONG_Z = 2;

        /** FREE turns any way; otherwise the box is too narrow to turn in, so it only faces along that axis. */
        int lockedAxis = FREE;

        private final double halfLength;

        private final double halfHeight;

        Fish(Entity entity) {
            this.entity = entity;

            if (entity == null) {
                scale = AquariumCreatures.TANK_SCALE;
                halfLength = 0;
                halfHeight = 0;
            } else {
                var type = entity.getType();
                scale = com.human.common.gameplay.aquarium.AquariumSizes.scale(type);
                // 10% spare, so the nose and tail stay clear of the glass.
                halfLength = com.human.common.gameplay.aquarium.AquariumSizes.inTankLength(type) / 2.0 * 1.1;
                halfHeight = entity.getBbHeight() * scale / 2.0;
            }

            turnRate = 240.0 / Math.max(1.0, halfLength);
        }

        /**
         * Insets the tank's box by this creature's half length (any facing) and half height; a box too small centres
         * it.
         */
        void fit(double x0, double x1, double y0, double y1, double z0, double z1) {
            var turnsInX = x1 - x0 >= halfLength * 2.0;
            var turnsInZ = z1 - z0 >= halfLength * 2.0;

            // Free turning needs room both ways. Otherwise it faces the long way and keeps to the middle of the short
            // side, where its body's width fits.
            if (turnsInX && turnsInZ) {
                lockedAxis = FREE;
            } else {
                lockedAxis = x1 - x0 >= z1 - z0 ? ALONG_X : ALONG_Z;
            }

            var reachX = lockedAxis == ALONG_Z ? 0.0 : halfLength;
            var reachZ = lockedAxis == ALONG_X ? 0.0 : halfLength;

            if (lockedAxis == ALONG_X) {
                reachZ = Double.MAX_VALUE;
            } else if (lockedAxis == ALONG_Z) {
                reachX = Double.MAX_VALUE;
            }

            minX = Math.min(x0 + reachX, (x0 + x1) / 2.0);
            maxX = Math.max(x1 - reachX, (x0 + x1) / 2.0);
            minY = Math.min(y0, (y0 + y1) / 2.0);
            maxY = Math.max(y1 - halfHeight * 2.0, (y0 + y1) / 2.0);
            minZ = Math.min(z0 + reachZ, (z0 + z1) / 2.0);
            maxZ = Math.max(z1 - reachZ, (z0 + z1) / 2.0);
        }
    }
}
