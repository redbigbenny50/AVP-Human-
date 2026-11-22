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
 * Nov 2 - a set of creatures swimming inside a box of water, shared by the lab aquarium tank and the old 2-wide
 * aquarium. Each creature is a display copy of what its item holds (never added to the world), drawn at 65% with its
 * own model and animation, wandering between random points in the box and turning smoothly toward where it is heading.
 * <p>
 * The box is in the caller's pose space, in blocks. A swim is rebuilt only when its creatures or its box change.
 * </p>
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
            f.x = lerp(this.minX, this.maxX);
            f.y = lerp(this.minY, this.maxY);
            f.z = lerp(this.minZ, this.maxZ);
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
                poseStack.scale(AquariumCreatures.TANK_SCALE, AquariumCreatures.TANK_SCALE, AquariumCreatures.TANK_SCALE);
                dispatcher.render(f.entity, 0, 0, 0, f.yaw, partialTick, poseStack, buffers, light);
                poseStack.popPose();
            }
        } finally {
            // the level renderer sets this from the player's option every frame; put that value back for the rest of it
            dispatcher.setRenderShadow(mc.options.entityShadows().get());
        }
    }

    private double lerp(double a, double b) {
        return a + random.nextDouble() * (b - a);
    }

    private void pickTarget(Fish f) {
        f.tx = lerp(minX, maxX);
        f.ty = lerp(minY, maxY);
        f.tz = lerp(minZ, maxZ);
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
        f.yaw = Mth.approachDegrees(f.yaw, want, (float) (240.0 * dt));
    }

    private static final class Fish {

        final Entity entity;

        double x, y, z, tx, ty, tz;

        float yaw;

        Fish(Entity entity) {
            this.entity = entity;
        }
    }
}
