package com.human.client.effect;

import com.human.common.network.packet.S2CGunKillEffectPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Kill-only blood spray. A jet's line, flight physics, collision and decal share one trajectory.
 */
public final class GunKillBloodEffect {

    private static final int MAX_JETS = 160;

    private static final int MAX_SPLATS = 64;

    private static final List<BloodJet> JETS = new ArrayList<>();

    private static final List<BloodSplat> SPLATS = new ArrayList<>();

    public static void spawn(S2CGunKillEffectPayload payload) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.player.distanceToSqr(payload.position()) > 128.0D * 128.0D) {
            return;
        }

        var random = RandomSource.create(payload.seed());
        var baseDirection = payload.direction().normalize();
        // Dec 4 - a hit that only throws sparks (a machine, a golem of no colour) sprays nothing on a kill.
        if (payload.fluidType() == FLUID_SPARKS) {
            return;
        }

        var color = colorFor(payload.fluidType());
        var stains = stains(payload.fluidType());
        // A normal-sized mob should produce a sharp burst, not a wall of blood.
        var count = Math.min(payload.burstCount(), 18);
        for (int index = 0; index < count; index++) {
            var scatter = randomUnitVector(random);
            var direction = baseDirection.scale(0.58D).add(scatter.scale(0.82D)).normalize();
            var velocity = direction.scale(0.12D + random.nextDouble() * 0.16D)
                .add(0.0D, 0.08D + random.nextDouble() * 0.12D, 0.0D);
            addJet(new BloodJet(payload.position(), velocity, 0.20F + random.nextFloat() * 0.60F, 140, color, stains));
        }
    }

    /** Drops every jet and splat (leaving a world - see VoxelGunEffects.clientTick). */
    public static void clear() {
        JETS.clear();
        SPLATS.clear();
    }

    public static void tick(Minecraft minecraft) {
        for (Iterator<BloodJet> iterator = JETS.iterator(); iterator.hasNext();) {
            var jet = iterator.next();
            if (!jet.tick(minecraft)) {
                iterator.remove();
            }
        }
        for (Iterator<BloodSplat> iterator = SPLATS.iterator(); iterator.hasNext();) {
            var splat = iterator.next();
            splat.age++;
            if (splat.age >= splat.lifetime) {
                iterator.remove();
            }
        }
    }

    public static void render(PoseStack poseStack, MultiBufferSource buffers, Vec3 cameraPosition, float partialTick) {
        var matrix = poseStack.last().pose();
        var lineVertices = buffers.getBuffer(RenderType.lines());
        for (var jet : JETS) {
            // A jet stays solid while it is flying. It vanishes only on its own impact,
            // where it immediately leaves its splat.
            var alpha = 0.92F;
            addLine(
                lineVertices,
                matrix,
                jet.tail.subtract(cameraPosition),
                jet.head.add(jet.velocity.scale(partialTick)).subtract(cameraPosition),
                jet.color,
                alpha
            );
        }

        var quadVertices = buffers.getBuffer(RenderType.debugQuads());
        for (var splat : SPLATS) {
            var alpha = 0.78F * (1.0F - ((splat.age + partialTick) / splat.lifetime));
            addSplat(quadVertices, matrix, splat.position.subtract(cameraPosition), splat.normal, splat.radius, splat.color, alpha);
        }
    }

    private static void addJet(BloodJet jet) {
        if (JETS.size() >= MAX_JETS) {
            JETS.removeFirst();
        }
        JETS.add(jet);
    }

    private static void addSplat(BloodSplat splat) {
        for (var existing : SPLATS) {
            if (existing.normal.equals(splat.normal) && existing.position.distanceToSqr(splat.position) < 0.08D) {
                return;
            }
        }
        if (SPLATS.size() >= MAX_SPLATS) {
            SPLATS.removeFirst();
        }
        SPLATS.add(splat);
    }

    private static Vec3 randomUnitVector(RandomSource random) {
        return new Vec3(random.nextDouble() * 2.0D - 1.0D, random.nextDouble() * 2.0D - 1.0D, random.nextDouble() * 2.0D - 1.0D)
            .normalize();
    }

    /**
     * Dec 4 - the codes HitScanGunAttackAction.dataFluidType sends for a creature's BLib blood type: sparks only, or a
     * colour in the low 24 bits, which may glow, or may be dry chips (bone) that leave no mark.
     */
    private static final int FLUID_SPARKS = 8;

    private static final int FLUID_CUSTOM = 0x40000000;

    private static final int FLUID_CUSTOM_GLOW = 0x20000000;

    private static final int FLUID_CUSTOM_DRY = 0x10000000;

    /** {@return whether this blood marks what it lands on} Bone chips do not: [stated] "No blood pools or drips". */
    private static boolean stains(int fluidType) {
        return (fluidType & FLUID_CUSTOM) == 0 || (fluidType & FLUID_CUSTOM_DRY) == 0;
    }

    /** How much a splat is darkened relative to its jet. Glowing blood is not darkened at all. */
    private static final float SPLAT_SHADE = 0.72F;

    private static final float GLOW = 1.0F;

    /**
     * {@return red, green, blue and splat shade for a blood type} The fourth value is how much a splat is darkened:
     * {@link #SPLAT_SHADE} for ordinary blood, {@link #GLOW} for blood that glows. The hit shards read only the first
     * three.
     * <p>
     * ⚠ Every gun blood effect is drawn with plain colour shaders (lines, debug quads) that ignore world light, so all
     * blood is already full-bright in the dark; glowing blood stands out by being brighter and never darkened.
     */
    static float[] colorFor(int fluidType) {
        if ((fluidType & FLUID_CUSTOM) != 0) {
            var red = (fluidType >> 16 & 0xFF) / 255.0F;
            var green = (fluidType >> 8 & 0xFF) / 255.0F;
            var blue = (fluidType & 0xFF) / 255.0F;

            // Dry chips (bone) are their own colour exactly: black must stay black.
            if ((fluidType & FLUID_CUSTOM_DRY) != 0) {
                return new float[] { red, green, blue, GLOW };
            }

            // The files hold the colour of a stain on the ground, which is darker than blood in the air: lifted the way
            // the red here (0.92) sits above the red stain (0.56), and no further.
            var lift = Math.min(1.65F, 0.92F / Math.max(0.05F, Math.max(red, Math.max(green, blue))));

            return new float[] {
                Math.min(1.0F, red * lift),
                Math.min(1.0F, green * lift),
                Math.min(1.0F, blue * lift),
                (fluidType & FLUID_CUSTOM_GLOW) != 0 ? GLOW : SPLAT_SHADE };
        }

        return switch (fluidType) {
            // These are the base RGB values used by AVP-Alien's AcidParticle, BlueAcidParticle and
            // IrradiatedAcidParticle.
            case 1 -> new float[] { 160.0F / 255.0F, 158.0F / 255.0F, 9.0F / 255.0F, SPLAT_SHADE };
            // Synthetics: milky white. Oct 18 - [stated] "synthetics would bleed white" (they shared the blue before).
            case 2 -> new float[] { 242.0F / 255.0F, 242.0F / 255.0F, 234.0F / 255.0F, SPLAT_SHADE };
            // Nether: blue.
            case 3 -> new float[] { 78.0F / 255.0F, 101.0F / 255.0F, 229.0F / 255.0F, SPLAT_SHADE };
            // Irradiated: an ice blue, almost white, and it glows. Nov 30 - [stated] "nether is blue the irradiated are
            // an
            // ice blue almost white" (it was the nether blue). The pale tone of the irradiated glowmasks, #C6FBF7.
            case 4 -> new float[] { 198.0F / 255.0F, 251.0F / 255.0F, 247.0F / 255.0F, GLOW };
            // Yautja: the bright highlight green of avp_predator's yautja blood on the ground (#60ff40), never
            // darkened - [stated] "the yautja blood would glow ... a slightly brighter green but it has to glow".
            case 5 -> new float[] { 96.0F / 255.0F, 255.0F / 255.0F, 64.0F / 255.0F, GLOW };
            // Engineers: blue-grey. [stated] "engineers when we add them would have a blue grey blood".
            case 6 -> new float[] { 127.0F / 255.0F, 147.0F / 255.0F, 168.0F / 255.0F, SPLAT_SHADE };
            // Black goo mutants: dark charcoal - [stated] "black blood or a dark charcoal". Pure black would vanish.
            case 7 -> new float[] { 38.0F / 255.0F, 38.0F / 255.0F, 43.0F / 255.0F, SPLAT_SHADE };
            // Sparks: the same orange a round throws off a block.
            case FLUID_SPARKS -> new float[] { 1.0F, 0.58F, 0.12F, GLOW };
            default -> new float[] { 0.92F, 0.015F, 0.02F, SPLAT_SHADE };
        };
    }

    private static void addLine(VertexConsumer vertices, org.joml.Matrix4f matrix, Vec3 start, Vec3 end, float[] color, float alpha) {
        vertices.addVertex(matrix, (float) start.x, (float) start.y, (float) start.z)
            .setColor(color[0], color[1], color[2], alpha)
            .setNormal(0.0F, 1.0F, 0.0F);
        vertices.addVertex(matrix, (float) end.x, (float) end.y, (float) end.z)
            .setColor(color[0], color[1], color[2], alpha)
            .setNormal(0.0F, 1.0F, 0.0F);
    }

    private static void addSplat(
        VertexConsumer vertices,
        org.joml.Matrix4f matrix,
        Vec3 center,
        Vec3 normal,
        float radius,
        float[] color,
        float alpha
    ) {
        var firstAxis = Math.abs(normal.y) < 0.9D
            ? normal.cross(new Vec3(0.0D, 1.0D, 0.0D)).normalize()
            : normal.cross(new Vec3(1.0D, 0.0D, 0.0D)).normalize();
        var secondAxis = normal.cross(firstAxis).normalize();
        addQuad(
            vertices,
            matrix,
            center.add(firstAxis.scale(-radius)).add(secondAxis.scale(-radius * 0.62D)),
            center.add(firstAxis.scale(radius)).add(secondAxis.scale(-radius * 0.62D)),
            center.add(firstAxis.scale(radius)).add(secondAxis.scale(radius * 0.62D)),
            center.add(firstAxis.scale(-radius)).add(secondAxis.scale(radius * 0.62D)),
            color,
            alpha
        );
    }

    private static void addQuad(
        VertexConsumer vertices,
        org.joml.Matrix4f matrix,
        Vec3 a,
        Vec3 b,
        Vec3 c,
        Vec3 d,
        float[] color,
        float alpha
    ) {
        vertices.addVertex(matrix, (float) a.x, (float) a.y, (float) a.z)
            .setColor(color[0] * color[3], color[1] * color[3], color[2] * color[3], alpha)
            .setNormal(0.0F, 1.0F, 0.0F);
        vertices.addVertex(matrix, (float) b.x, (float) b.y, (float) b.z)
            .setColor(color[0] * color[3], color[1] * color[3], color[2] * color[3], alpha)
            .setNormal(0.0F, 1.0F, 0.0F);
        vertices.addVertex(matrix, (float) c.x, (float) c.y, (float) c.z)
            .setColor(color[0] * color[3], color[1] * color[3], color[2] * color[3], alpha)
            .setNormal(0.0F, 1.0F, 0.0F);
        vertices.addVertex(matrix, (float) d.x, (float) d.y, (float) d.z)
            .setColor(color[0] * color[3], color[1] * color[3], color[2] * color[3], alpha)
            .setNormal(0.0F, 1.0F, 0.0F);
    }

    private static final class BloodJet {

        private Vec3 head;

        private Vec3 tail;

        private Vec3 velocity;

        private final float maxTrailLength;

        private final int lifetime;

        private final float[] color;

        /** False for dry chips, which stop where they land and leave nothing. */
        private final boolean stains;

        private int age;

        private BloodJet(Vec3 position, Vec3 velocity, float maxTrailLength, int lifetime, float[] color, boolean stains) {
            this.stains = stains;
            this.head = position;
            this.tail = position;
            this.velocity = velocity;
            this.maxTrailLength = maxTrailLength;
            this.lifetime = lifetime;
            this.color = color;
        }

        private boolean tick(Minecraft minecraft) {
            var nextHead = head.add(velocity);
            var hit = minecraft.level.clip(
                new ClipContext(head, nextHead, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, minecraft.player)
            );
            if (hit.getType() == HitResult.Type.BLOCK) {
                if (!stains) {
                    return false;
                }

                var normal = Vec3.atLowerCornerOf(hit.getDirection().getNormal());
                addSplat(
                    new BloodSplat(hit.getLocation().add(normal.scale(0.018D)), normal, Math.min(0.28F, maxTrailLength * 0.15F), color)
                );
                return false;
            }

            head = nextHead;
            if (head.distanceTo(tail) > maxTrailLength) {
                tail = head.subtract(velocity.normalize().scale(maxTrailLength));
            }
            velocity = velocity.add(0.0D, -0.012D, 0.0D).scale(0.975D);
            return ++age < lifetime;
        }
    }

    private static final class BloodSplat {

        private final Vec3 position;

        private final Vec3 normal;

        private final float radius;

        private final float[] color;

        private final int lifetime = 110;

        private int age;

        private BloodSplat(Vec3 position, Vec3 normal, float radius, float[] color) {
            this.position = position;
            this.normal = normal;
            this.radius = radius;
            this.color = color;
        }
    }

    private GunKillBloodEffect() {}
}
