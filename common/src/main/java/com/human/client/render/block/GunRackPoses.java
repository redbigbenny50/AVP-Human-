package com.human.client.render.block;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Nov 2 - how each avp_human gun sits on a weapon rack, measured from the gun's own model (BLib's baked geometry: X
 * mirrored, cube and bone rotations Z-Y-X about the mirrored pivots, arms and muzzle flash left out, as BLib hides them
 * in item renders).
 * <p>
 * [stated] Nov 2: guns on the floor racks stand UPRIGHT (barrel up) - edge-on, so the narrow bays never overlap - and
 * on the wall rack they lie HORIZONTAL, barrel sideways, profile out. Each entry: a 3x3 rotation (rows) taking the
 * model into rack space, the anchor (rotated model pixels: bottom-centre for the floor racks, centre for the wall
 * rack), and the rotated size in pixels. A gun with no entry (another mod's) keeps the old item-frame mounting.
 * </p>
 */
public final class GunRackPoses {

    /**
     * One mode of one gun: rotation (row-major 3x3), anchor (3), rotated extent (3) - model pixels - and its size
     * correction (1 for most guns).
     */
    public record Pose(
        float[] rotation,
        float[] anchor,
        float[] extent,
        float size
    ) {}

    /**
     * [stated] Nov 2: "the pistol is still too big ... the pistol should not be bigger than a shotgun." The M88MOD4's
     * model is 19 x 12 px against the M41A's 26 x 9 - three quarters of a rifle where a real pistol is about a third
     * (its hand display transforms scale it down). On a rack it is drawn at true model size, so it is corrected here.
     */
    // [stated] Nov 2: "smartgun in the gunrack is smaller than it should be". Its model is authored at about two thirds
    // of
    // the others' scale and relies on its display transforms (held at 1.2x in third person against the M41A's 0.8x), so
    // drawn at true model scale it came out small: 1.2 / 0.8 = 1.5 restores its proportion to the other guns.
    private static final Map<String, Float> SIZE = Map.of("m88mod4_combat_pistol", 0.6F, "m56_smartgun", 1.5F);

    private static final Map<ResourceLocation, Pose> FLOOR = new HashMap<>();

    private static final Map<ResourceLocation, Pose> WALL = new HashMap<>();

    static {
        Map<ResourceLocation, Pose> map = null;
        put(
            map,
            "chem_thrower",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                -6.6132F,
                0.8648F,
                8.7049F,
                29.3282F,
                16.7076F }
        );
        put(
            map,
            "chem_thrower",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                8.0509F,
                -0.8648F,
                -1.0000F,
                29.3282F,
                16.7076F,
                8.7049F }
        );
        put(
            map,
            "f903we_rifle",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -0.0050F,
                -13.1000F,
                -5.0505F,
                2.5525F,
                26.0000F,
                9.2989F }
        );
        put(
            map,
            "f903we_rifle",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                -0.1000F,
                5.0505F,
                0.0050F,
                26.0000F,
                9.2989F,
                2.5525F }
        );
        put(
            map,
            "flamethrower_sevastopol",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                0.0847F,
                -25.7150F,
                2.6005F,
                6.8742F,
                53.4300F,
                19.8363F }
        );
        put(
            map,
            "flamethrower_sevastopol",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                1.0000F,
                -2.6005F,
                -0.0847F,
                53.4300F,
                19.8363F,
                6.8742F }
        );
        put(
            map,
            "m37_12_shotgun",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                0.0000F,
                -15.6010F,
                -4.9421F,
                4.0000F,
                33.6510F,
                9.5357F }
        );
        put(
            map,
            "m37_12_shotgun",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                1.2245F,
                4.9421F,
                0.0000F,
                33.6510F,
                9.5357F,
                4.0000F }
        );
        put(
            map,
            "m41a_pulse_rifle",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -0.0000F,
                -12.2000F,
                -7.9050F,
                3.0000F,
                26.4000F,
                9.0100F }
        );
        put(
            map,
            "m41a_pulse_rifle",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                1.0000F,
                7.9050F,
                0.0000F,
                26.4000F,
                9.0100F,
                3.0000F }
        );
        put(
            map,
            "m42a3_sniper_rifle",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                0.0000F,
                -13.4000F,
                -3.6557F,
                3.0408F,
                28.8500F,
                6.4201F }
        );
        put(
            map,
            "m42a3_sniper_rifle",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                1.0250F,
                3.6557F,
                0.0000F,
                28.8500F,
                6.4201F,
                3.0408F }
        );
        put(
            map,
            "m4ra_battle_rifle",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -0.1585F,
                -11.3565F,
                -5.1054F,
                2.2130F,
                22.4565F,
                5.8676F }
        );
        put(
            map,
            "m4ra_battle_rifle",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                -0.1282F,
                5.1054F,
                0.1585F,
                22.4565F,
                5.8676F,
                2.2130F }
        );
        put(
            map,
            "m56_smartgun",
            true,
            new float[] {
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                -1.0000F,
                0.0000F,
                0.0000F,
                2.3296F,
                -6.9893F,
                0.0940F,
                4.0500F,
                23.7693F,
                4.6513F }
        );
        put(
            map,
            "m56_smartgun",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                4.8954F,
                -0.0940F,
                -2.3296F,
                23.7693F,
                4.6513F,
                4.0500F }
        );
        put(
            map,
            "m6b_rocket_launcher",
            true,
            new float[] {
                1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                -0.9810F,
                -15.7000F,
                6.1824F,
                7.2733F,
                29.0000F,
                11.0752F }
        );
        put(
            map,
            "m6b_rocket_launcher",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                0.0000F,
                -1.2000F,
                -6.1824F,
                0.9810F,
                29.0000F,
                11.0752F,
                7.2733F }
        );
        put(
            map,
            "m88mod4_combat_pistol",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                0.0000F,
                -9.8133F,
                -6.1359F,
                2.4820F,
                19.2086F,
                12.2766F }
        );
        put(
            map,
            "m88mod4_combat_pistol",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                -0.2090F,
                6.1359F,
                0.0000F,
                19.2086F,
                12.2766F,
                2.4820F }
        );
        put(
            map,
            "old_painless",
            true,
            new float[] {
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                -1.0000F,
                0.0000F,
                0.0000F,
                12.5157F,
                -3.8328F,
                -1.8580F,
                12.9289F,
                31.3357F,
                13.8689F }
        );
        put(
            map,
            "old_painless",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                11.8351F,
                1.8580F,
                -12.5157F,
                31.3357F,
                13.8689F,
                12.9289F }
        );
        put(
            map,
            "zx_76_shotgun",
            true,
            new float[] {
                -1.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                -1.0448F,
                -19.2371F,
                -9.4103F,
                4.6279F,
                46.2381F,
                12.7794F }
        );
        put(
            map,
            "zx_76_shotgun",
            false,
            new float[] {
                0.0000F,
                0.0000F,
                -1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                1.0000F,
                0.0000F,
                0.0000F,
                3.8820F,
                9.4103F,
                1.0448F,
                46.2381F,
                12.7794F,
                4.6279F }
        );
    }

    private GunRackPoses() {}

    private static void put(Map<ResourceLocation, Pose> unused, String gun, boolean floor, float[] v) {
        var pose = new Pose(
            new float[] { v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8] },
            new float[] { v[9], v[10], v[11] },
            new float[] { v[12], v[13], v[14] },
            SIZE.getOrDefault(gun, 1.0F)
        );
        (floor ? FLOOR : WALL).put(com.human.HumanResources.location(gun), pose);
    }

    /** The pose for this gun on a floor rack (upright) or the wall rack (horizontal), or null when it has none. */
    public static @Nullable Pose of(Item item, boolean floor) {
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
        return (floor ? FLOOR : WALL).get(id);
    }
}
