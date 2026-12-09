package com.human.common.gameplay.block.cryo;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Freezing a mob into a tank and getting it back out.
 * <p>
 * A mob fits when its width fits the tank's narrower side and its height the tank's height, shrunk by up to 15% if
 * needed. Release loads the saved entity as the game loads one from disk. The caller clears the stored copy only after
 * a successful release, so a failed one leaves the specimen in the tank.
 */
public final class CryoSpecimens {

    /** How far a mob may be shrunk to fit. */
    public static final float SQUEEZE_SCALE = 0.85F;

    /**
     * A specimen that fits but comes within this many blocks of the tank's width or height is squeezed too, so it does
     * not press against the glass or cap (a villager is 1.95 tall in a 2 tall tank).
     */
    public static final float BORDER_ROOM = 0.15F;

    private static final double BREAKOUT_TARGET_RANGE = 16.0;

    private CryoSpecimens() {}

    /**
     * avp_alien castes whose frozen (curled) pose stands taller than their hitbox, in blocks, measured from their
     * models. Matched on the end of the id so every strain is covered. Only height follows the pose; anything not
     * listed fits by its hitbox.
     */
    private static final java.util.Map<String, Float> FROZEN_POSE_HEIGHTS = java.util.Map.of(
        "queen",
        6.65F,
        "empress",
        7.6F,
        "harbinger",
        7.0F,
        "praetorian",
        4.45F,
        "predalien",
        4.45F,
        "ravager",
        4.1F,
        "crusher",
        2.9F
    );

    /**
     * avp_alien castes whose body is wider than their hitbox (several get narrow hitboxes to path through hive halls),
     * measured across the shoulders and arms in blocks. Length is left out: tails curl into the frozen pose, which the
     * renderer fits. Matched on the end of the id; anything not listed fits by its hitbox.
     */
    private static final java.util.Map<String, Float> FROZEN_POSE_WIDTHS = java.util.Map.ofEntries(
        java.util.Map.entry("queen", 5.6F),
        java.util.Map.entry("empress", 3.4F),
        java.util.Map.entry("harbinger", 3.0F),
        java.util.Map.entry("ravager", 2.39F),
        java.util.Map.entry("crusher", 2.3F),
        java.util.Map.entry("praetorian", 1.68F),
        java.util.Map.entry("predalien", 1.51F),
        java.util.Map.entry("boiler", 1.45F),
        java.util.Map.entry("chrysalis", 1.25F),
        java.util.Map.entry("carrier", 1.08F)
    );

    /**
     * The narrowest tank this kind of creature may ever go in, whatever its size: eggs, facehuggers, chestbursters and
     * adolescents fit a 1x1, every other xenomorph and every avp_predator mob needs 2x2. Anything else fits by size
     * alone.
     */
    public static int minimumAcross(net.minecraft.resources.ResourceLocation id) {
        var path = id.getPath();

        switch (id.getNamespace()) {
            case "avp_alien" -> {
                var small = path.contains("ovomorph")
                    || path.contains("facehugger")
                    || path.contains("chestburster")
                    || path.contains("adolescent");
                return small ? 1 : 2;
            }
            case "avp_predator" -> {
                return 2;
            }
            default -> {
                return 1;
            }
        }
    }

    /**
     * The fit, with the minimum-width rule above applied first: 0 when the tank is narrower than this kind may ever go
     * in.
     */
    public static float fitScale(
        CryotankBlockEntity tank,
        net.minecraft.resources.ResourceLocation id,
        float width,
        float height
    ) {
        if (Math.min(tank.sizeX(), tank.sizeZ()) < minimumAcross(id)) {
            return 0.0F;
        }
        return fitScale(tank, width, height);
    }

    /** How wide this mob is frozen: its hitbox, or its body where that is wider (FROZEN_POSE_WIDTHS). */
    public static float frozenWidth(net.minecraft.world.entity.Entity mob) {
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        var scale = mob instanceof net.minecraft.world.entity.LivingEntity living ? living.getScale() : 1.0F;
        return poseSize(FROZEN_POSE_WIDTHS, id, scale, mob.getBbWidth());
    }

    /**
     * The frozen width and height of a stored specimen, from its saved entity id, for a tank re-formed around a
     * creature already inside. {@code hitboxWidth} and {@code hitboxHeight} were stored at freezing and already include
     * its scale.
     */
    public static float[] frozenSize(net.minecraft.nbt.CompoundTag tag, float hitboxWidth, float hitboxHeight) {
        var id = net.minecraft.resources.ResourceLocation.tryParse(tag.getString("id"));
        if (id == null) {
            return new float[] { hitboxWidth, hitboxHeight };
        }
        return new float[] {
            poseSize(FROZEN_POSE_WIDTHS, id, 1.0F, hitboxWidth),
            poseSize(FROZEN_POSE_HEIGHTS, id, 1.0F, hitboxHeight) };
    }

    private static float poseSize(
        java.util.Map<String, Float> table,
        net.minecraft.resources.ResourceLocation id,
        float scale,
        float hitbox
    ) {
        if (!"avp_alien".equals(id.getNamespace())) {
            return hitbox;
        }
        var path = id.getPath();
        for (var entry : table.entrySet()) {
            if (path.equals(entry.getKey()) || path.endsWith("_" + entry.getKey())) {
                return Math.max(hitbox, entry.getValue() * scale);
            }
        }
        return hitbox;
    }

    /** How tall this mob stands frozen: its hitbox, or its frozen pose where that is taller (FROZEN_POSE_HEIGHTS). */
    public static float frozenHeight(net.minecraft.world.entity.Entity mob) {
        var hitbox = mob.getBbHeight();
        var id = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());

        if (!"avp_alien".equals(id.getNamespace())) {
            return hitbox;
        }

        var path = id.getPath();
        var scale = mob instanceof net.minecraft.world.entity.LivingEntity living ? living.getScale() : 1.0F;

        for (var entry : FROZEN_POSE_HEIGHTS.entrySet()) {
            if (path.equals(entry.getKey()) || path.endsWith("_" + entry.getKey())) {
                return Math.max(hitbox, entry.getValue() * scale);
            }
        }

        return hitbox;
    }

    /**
     * @return 1 if it fits with room to spare, {@value #SQUEEZE_SCALE} if it only fits squeezed or would sit within
     *         {@value #BORDER_ROOM} of the tank's width or height, or 0 if it does not fit at all
     */
    public static float fitScale(CryotankBlockEntity tank, float width, float height) {
        var across = Math.min(tank.sizeX(), tank.sizeZ());

        if (width <= across - BORDER_ROOM && height <= tank.sizeY() - BORDER_ROOM) {
            return 1.0F;
        }

        if (width * SQUEEZE_SCALE <= across && height * SQUEEZE_SCALE <= tank.sizeY()) {
            return SQUEEZE_SCALE;
        }

        return 0.0F;
    }

    /**
     * Saves the mob into the tank and removes it from the world. The caller has already checked it fits.
     *
     * @return false if the mob could not be saved (it is riding something the game will not save it apart from)
     */
    public static boolean freeze(CryotankBlockEntity tank, Mob mob, float scale) {
        return freezeInto(tank, mob, scale);
    }

    /**
     * Draws genes from a frozen specimen with a syringe, under the donor's usual recovery time. The specimen is rebuilt
     * from the tank's data (never added to the world), drawn from by the live-mob rule ({@link
     * com.human.common.gameplay.item.SyringeItem#extract}), and saved back with its recovery time.
     */
    public static void drawSample(
        net.minecraft.server.level.ServerLevel level,
        CryotankBlockEntity tank,
        net.minecraft.world.entity.player.Player player,
        net.minecraft.world.item.ItemStack syringe,
        net.minecraft.world.InteractionHand hand
    ) {
        var stored = tank.getSpecimen();

        if (stored == null) {
            return;
        }

        var rebuilt = net.minecraft.world.entity.EntityType.create(stored.copy(), level).orElse(null);

        if (!(rebuilt instanceof net.minecraft.world.entity.LivingEntity donor)) {
            player.displayClientMessage(
                net.minecraft.network.chat.Component.literal("This specimen has no genetic data to extract."),
                true
            );
            return;
        }

        // Inside the tank, for anything the draw reads from where the donor stands (its loot genes).
        var centre = net.minecraft.world.phys.Vec3.atCenterOf(tank.getBlockPos());
        donor.moveTo(centre.x, centre.y, centre.z, donor.getYRot(), donor.getXRot());

        if (com.human.common.gameplay.item.SyringeItem.extract(syringe, player, hand, donor, true)) {
            var updated = new CompoundTag();

            if (donor.saveAsPassenger(updated)) {
                tank.replaceSpecimenData(updated);
            }
        }
    }

    private static boolean freezeInto(CryotankBlockEntity tank, Mob mob, float scale) {
        mob.ejectPassengers();
        mob.stopRiding();

        // A netted mob is freed before it is saved, so the stored specimen carries no net.
        com.human.compatibility.avp_predator.HumanPredatorNet.release(mob);

        var tag = new CompoundTag();

        if (!mob.saveAsPassenger(tag)) {
            return false;
        }

        // The leash is not part of the frozen mob. The holder keeps the lead or cord - see the caller.
        tag.remove("leash");

        // Clear what it was doing at capture: no momentum, no banked fall damage, and not on fire (a burning specimen
        // would be drawn in flames in the tank forever).
        var stillness = new net.minecraft.nbt.ListTag();

        for (int axis = 0; axis < 3; axis++) {
            stillness.add(net.minecraft.nbt.DoubleTag.valueOf(0.0));
        }

        tag.put("Motion", stillness);
        tag.putFloat("FallDistance", 0.0F);
        tag.putShort("Fire", (short) -1);

        // The data sheet is read from the LIVE mob, before it is gone.
        var card = SpecimenCard.of(mob);

        tank.setSpecimen(tag, scale, mob.getBbWidth(), mob.getBbHeight());
        tank.setCard(card);
        mob.discard();
        return true;
    }

    /**
     * Spawns a tank's specimen outside the tank, since the tank's blocks are solid and it would suffocate inside them.
     * Tries {@code preferred} (a just-broken block) first, then on top of the tank, around its base, then further out.
     */
    public static boolean releaseFromTank(
        ServerLevel level,
        CryotankBlockEntity tank,
        @org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos preferred,
        boolean brokeOut
    ) {
        return releaseFromTankEntity(level, tank, preferred, brokeOut) != null;
    }

    /** As {@link #releaseFromTank}, handing back the specimen that came out (or null). */
    public static @org.jetbrains.annotations.Nullable Entity releaseFromTankEntity(
        ServerLevel level,
        CryotankBlockEntity tank,
        @org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos preferred,
        boolean brokeOut
    ) {
        var tag = tank.getSpecimen();

        if (tag == null) {
            return null;
        }

        if (preferred != null) {
            var at = preferred.getBottomCenter();

            if (fits(level, at, tank.specimenWidth(), tank.specimenHeight())) {
                return spawn(level, tag, at, brokeOut);
            }
        }

        return releaseNearEntity(
            level,
            tag,
            tank.getBlockPos(),
            tank.sizeX(),
            tank.sizeY(),
            tank.sizeZ(),
            tank.specimenWidth(),
            tank.specimenHeight(),
            brokeOut
        );
    }

    /**
     * Spawns a specimen at the first free spot around a {@code sx x sy x sz} box whose lowest corner is {@code min}.
     */
    public static boolean releaseNear(
        ServerLevel level,
        CompoundTag tag,
        net.minecraft.core.BlockPos min,
        int sx,
        int sy,
        int sz,
        float width,
        float height,
        boolean brokeOut
    ) {
        return releaseNearEntity(level, tag, min, sx, sy, sz, width, height, brokeOut) != null;
    }

    private static @org.jetbrains.annotations.Nullable Entity releaseNearEntity(
        ServerLevel level,
        CompoundTag tag,
        net.minecraft.core.BlockPos min,
        int sx,
        int sy,
        int sz,
        float width,
        float height,
        boolean brokeOut
    ) {
        var centreX = min.getX() + sx / 2.0;
        var centreZ = min.getZ() + sz / 2.0;

        // On top, centred.
        var top = new Vec3(centreX, min.getY() + sy, centreZ);

        if (fits(level, top, width, height)) {
            return spawn(level, tag, top, brokeOut);
        }

        // Then around the base, one ring at a time, a few blocks out at most.
        var halfWidth = Math.max(0.5, width / 2.0);

        for (int ring = 0; ring <= 3; ring++) {
            var reach = ring + halfWidth + 0.05;

            for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                var at = new Vec3(
                    centreX + direction.getStepX() * (sx / 2.0 + reach),
                    min.getY(),
                    centreZ + direction.getStepZ() * (sz / 2.0 + reach)
                );

                if (fits(level, at, width, height)) {
                    return spawn(level, tag, at, brokeOut);
                }
            }
        }

        // Nowhere clear: on top anyway. Better a cramped specimen than one that can never come out.
        return spawn(level, tag, top, brokeOut);
    }

    private static boolean fits(ServerLevel level, Vec3 at, float width, float height) {
        var half = Math.max(0.3, width / 2.0);
        var box = new net.minecraft.world.phys.AABB(
            at.x - half,
            at.y,
            at.z - half,
            at.x + half,
            at.y + Math.max(0.5, height),
            at.z + half
        );

        return level.isLoaded(net.minecraft.core.BlockPos.containing(at)) && level.noCollision(box);
    }

    /**
     * Spawns a stored specimen at {@code at}.
     *
     * @param brokeOut true for a thaw breakout or a broken tank: the specimen comes out awake and turns on the nearest
     *                 player. False for a deliberate release from the controller.
     * @return true once the entity is in the world
     */
    public static boolean release(ServerLevel level, CompoundTag tag, Vec3 at, boolean brokeOut) {
        return spawn(level, tag, at, brokeOut) != null;
    }

    private static @org.jetbrains.annotations.Nullable Entity spawn(ServerLevel level, CompoundTag tag, Vec3 at, boolean brokeOut) {
        var entity = EntityType.loadEntityRecursive(
            tag.copy(),
            level,
            loaded -> {
                loaded.moveTo(at.x, at.y, at.z, loaded.getYRot(), loaded.getXRot());
                return loaded;
            }
        );

        if (entity == null || !level.tryAddFreshEntityWithPassengers(entity)) {
            return null;
        }

        // Specimens come out un-netted; this also covers ones frozen before nets were removed on the way in.
        if (entity instanceof net.minecraft.world.entity.LivingEntity living) {
            com.human.compatibility.avp_predator.HumanPredatorNet.release(living);
        }

        if (brokeOut && entity instanceof Mob mob) {
            Player nearest = level.getNearestPlayer(mob, BREAKOUT_TARGET_RANGE);

            if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                mob.setTarget(nearest);
            }
        }

        return entity;
    }
}
