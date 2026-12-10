package com.human.common.gameplay.item.gun.attack.projectile;

import com.human.Human;
import com.human.common.gameplay.entity.living.human.marine.MarineAllyUtil;
import com.human.common.gameplay.entity.projectile.ChemCloud;
import com.human.common.gameplay.item.gun.attack.GunAttackAction;
import com.human.common.gameplay.item.gun.attack.GunAttackConfig;
import com.human.common.gameplay.item.gun.chem.ChemCone;
import com.human.common.gameplay.item.gun.chem.ChemThrowerReloading;
import com.human.common.gameplay.item.gun.pipeline.GunShootResult;
import com.human.common.gameplay.vapor.VaporBlockEffects;
import com.human.common.gameplay.vapor.VaporEffects;
import com.human.common.network.packet.S2CChemBlastPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The chem thrower's shot: one tick of a directed blast, a cone about 8 blocks long ({@link ChemCone}) that acts on
 * everything in it at once. Blocks it touches get the vapor's block effect ({@link VaporBlockEffects}); living things
 * get {@link VaporEffects} by the cone's strength, never the shooter or their marines. The end lingers as a
 * {@link ChemCloud}, fed while the aim stays near it, and watchers are sent {@link S2CChemBlastPayload} each tick.
 */
public class ChemBlastGunAttackAction implements GunAttackAction {

    public static final ChemBlastGunAttackAction INSTANCE = new ChemBlastGunAttackAction();

    private static final int NEW_CLOUD_TICKS = 4;

    private static final double FEED_DISTANCE_SQR = 1.0;

    /**
     * Each shooter's cloud being fed. Weak keys, so a shooter who leaves drops out; the cloud is held weakly too,
     * because it holds its shooter, and a value that holds its own key keeps the entry (and the shooter's level) alive
     * for good.
     */
    private static final Map<Entity, java.lang.ref.WeakReference<ChemCloud>> CLOUDS =
        Collections.synchronizedMap(new WeakHashMap<>());

    /** When each shooter last started a NEW cloud (game time). */
    private static final Map<Entity, Long> LAST_SPAWN = Collections.synchronizedMap(new WeakHashMap<>());

    private ChemBlastGunAttackAction() {}

    /** Forgets every shooter when the server stops. */
    public static void clear() {
        CLOUDS.clear();
        LAST_SPAWN.clear();
    }

    @Override
    public GunShootResult shoot(GunAttackConfig gunAttackConfig) {
        var shooter = gunAttackConfig.shooter();

        if (!(shooter.level() instanceof ServerLevel level)) {
            return GunShootResult.SHOT;
        }

        var gun = gunAttackConfig.gunItemStack();

        // An empty gun is empty, in creative too: no vapor recorded means nothing fires.
        var kind = ChemThrowerReloading.onGun(gun);

        if (kind == null) {
            return GunShootResult.FAILURE;
        }

        // FLAME widens the end from 3 x 3 to 5 x 5; PIERCING makes the end linger longer.
        var farHalf = ChemCone.farHalf(level, gun);
        var lingerTicks = ChemCloud.lifetimeFor(level, gun);
        // POWER: a stronger vapor. PUNCH: the blast pushes what it catches along the cone.
        var potency = ChemCone.potency(level, gun);
        var punch = ChemCone.punch(level, gun);
        var nozzle = ChemCone.nozzle(shooter);
        var direction = shooter.getLookAngle().normalize();
        var reach = ChemCone.reach(level, nozzle, direction);
        var end = nozzle.add(direction.scale(reach));

        // Everything in the cone.
        var box = new AABB(nozzle, end).inflate(farHalf + 0.5D);

        for (var entity : level.getEntitiesOfClass(LivingEntity.class, box, LivingEntity::isAlive)) {
            if (entity == shooter || MarineAllyUtil.isMarineAlly(shooter, entity) || entity.isSpectator()) {
                continue;
            }

            var strength = ChemCone.strengthAt(
                entity.getBoundingBox().getCenter(),
                nozzle,
                direction,
                reach,
                farHalf,
                entity.getBbWidth() / 2.0D
            );

            if (strength > 0.0F) {
                VaporEffects.apply(level, kind, entity, strength, shooter, VaporEffects.Origin.CHEM_THROWER, 1, potency);

                if (punch > 0) {
                    push(entity, direction, punch * ChemCone.PUNCH_PUSH_PER_LEVEL * strength);
                }
            }
        }

        // The blast acts on the blocks it touches (the distributor's fog doesn't): a few points a tick, each touching
        // one block beside it.
        for (var sample = 0; sample < VaporBlockEffects.BLAST_SAMPLES_PER_TICK; sample++) {
            var point = ChemCone.randomPoint(nozzle, direction, reach, farHalf, level.random);
            var strength = ChemCone.strengthAt(point, nozzle, direction, reach, farHalf, 0.0D);

            VaporBlockEffects.touch(level, kind, BlockPos.containing(point), strength, level.random, potency);
        }

        // The lingering end - pulled back a little from the wall so it does not sit inside it.
        var cloudAt = nozzle.add(direction.scale(Math.max(0.0D, reach - farHalf * 0.5D)));
        var held = CLOUDS.get(shooter);
        var cloud = held == null ? null : held.get();
        var now = level.getGameTime();
        var lastSpawn = LAST_SPAWN.getOrDefault(shooter, Long.MIN_VALUE / 2);

        // Fed (and moved to the new end) while the aim stays within a block of it, or while it is too soon for a new
        // one; aimed away, the old one is left to disperse where it is and a new one starts.
        if (
            cloud != null && !cloud.isRemoved() && cloud.level() == level && cloud.getVapor() == kind
                && (cloud.position().distanceToSqr(cloudAt) <= FEED_DISTANCE_SQR || now - lastSpawn < NEW_CLOUD_TICKS)
        ) {
            cloud.feed(cloudAt.x, cloudAt.y, cloudAt.z);
            cloud.setPotency(potency);
        } else {
            cloud = new ChemCloud(level, shooter, kind, cloudAt.x, cloudAt.y, cloudAt.z, (float) farHalf, lingerTicks);
            cloud.setPotency(potency);
            level.addFreshEntity(cloud);
            CLOUDS.put(shooter, new java.lang.ref.WeakReference<>(cloud));
            LAST_SPAWN.put(shooter, now);
        }

        var payload = new S2CChemBlastPayload(
            (float) nozzle.x,
            (float) nozzle.y,
            (float) nozzle.z,
            (float) direction.x,
            (float) direction.y,
            (float) direction.z,
            (float) reach,
            (float) farHalf,
            kind.ordinal(),
            shooter.getId()
        );

        Human.MOD.networking().sendToAllClientsTrackingEntity(shooter, payload);

        if (shooter instanceof ServerPlayer serverPlayer) {
            Human.MOD.networking().sendToClient(serverPlayer, payload);
        }

        return GunShootResult.SHOT;
    }

    /**
     * PUNCH: a steady shove along the aim each tick it is caught, weaker where the blast is thin and less for anything
     * that resists knockback. hurtMarked so a player's client is told about the push.
     */
    private static void push(LivingEntity entity, net.minecraft.world.phys.Vec3 direction, double speed) {
        var resistance = entity.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        var scaled = speed * Math.max(0.0, 1.0 - resistance);

        if (scaled <= 0.0) {
            return;
        }

        entity.push(direction.x * scaled, direction.y * scaled * 0.5, direction.z * scaled);
        entity.hurtMarked = true;
    }
}
