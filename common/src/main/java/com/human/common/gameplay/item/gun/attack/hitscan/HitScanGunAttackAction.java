package com.human.common.gameplay.item.gun.attack.hitscan;

import com.blib.api.common.dismemberment.v1.hitbox.LimbHitboxRegistry;
import com.blib.api.common.enchantment.v1.EnchantmentUtil;
import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.Human;
import com.human.common.gameplay.entity.living.human.marine.MarineAllyUtil;
import com.human.common.gameplay.item.gun.GunAccuracyState;
import com.human.common.gameplay.item.gun.attack.GunAttackAction;
import com.human.common.gameplay.item.gun.attack.GunAttackConfig;
import com.human.common.gameplay.item.gun.attack.GunHitResult;
import com.human.common.gameplay.item.gun.debug.BulletTrajectoryDebug;
import com.human.common.gameplay.item.gun.pipeline.GunShootResult;
import com.human.common.network.packet.S2CGunKillEffectPayload;
import com.human.common.network.packet.S2CGunRecoilPayload;
import com.human.common.network.packet.S2CGunVoxelEffectPayload;
import com.human.compatibility.avp_alien.HumanAlienBlood;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/** A single server-owned ray pipeline for every conventional firearm. */
public final class HitScanGunAttackAction implements GunAttackAction {

    public static final HitScanGunAttackAction INSTANCE = new HitScanGunAttackAction();

    private static final double TRACE_EPSILON = 0.01D;

    /**
     * Dec 1 - how far past a mob's own box its limbs may reach: a xenomorph's tail trails well outside it, a queen's
     * further. Generous on purpose - this only decides which mobs get their limbs posed for a shot at all.
     */
    private static final double LIMB_REACH_MIN = 3.0D;

    private static final double LIMB_REACH_SCALE = 1.5D;

    private HitScanGunAttackAction() {}

    @Override
    public GunShootResult shoot(GunAttackConfig gunAttackConfig) {
        var shooter = gunAttackConfig.shooter();
        if (shooter.level().isClientSide) {
            return GunShootResult.SHOT;
        }

        var level = (ServerLevel) shooter.level();
        var fireMode = gunAttackConfig.fireModeConfig();
        var accuracyShot = GunAccuracyState.nextShot(shooter, fireMode);
        var origin = shooter.getEyePosition();
        var allHits = new ArrayList<GunHitResult>();
        var visualImpacts = new ArrayList<Impact>();
        var primaryImpact = Impact.miss(origin.add(accuracyShot.direction().scale(fireMode.range())));
        Impact visualImpact = primaryImpact;
        var pelletDamage = 1.0F / fireMode.pelletCount();

        for (int pellet = 0; pellet < fireMode.pelletCount(); pellet++) {
            var direction = pellet == 0
                ? accuracyShot.direction()
                : GunAccuracyState.scatter(
                    accuracyShot.direction(),
                    Math.max(fireMode.pelletSpreadDegrees(), accuracyShot.spread()),
                    shooter.getRandom()
                );
            var impact = tracePellet(gunAttackConfig, direction, pelletDamage, allHits);
            if (pellet == 0) {
                primaryImpact = impact;
                visualImpact = impact;
            }
            if (impact.hasVisualImpact()) {
                visualImpacts.add(impact);
            }
            // The center pellet remains the debug/primary visual point of aim.
            if (visualImpact.isMiss() && impact.entityImpact()) {
                visualImpact = impact;
            }
        }

        for (var impact : visualImpacts) {
            var effectPayload = new S2CGunVoxelEffectPayload(
                origin,
                impact.position(),
                impact.impactNormal(),
                shooter.getRandom().nextInt(),
                impact.entityImpact(),
                impact.fluidType()
            );
            level.players()
                .stream()
                .filter(player -> canSeeImpact(level, player, impact))
                .forEach(player -> Human.MOD.networking().sendToClient(player, effectPayload));
        }

        BulletTrajectoryDebug.renderShot(
            gunAttackConfig,
            origin,
            accuracyShot.direction(),
            origin.distanceTo(primaryImpact.position()),
            allHits.size(),
            EnchantmentUtil.getLevel(level, gunAttackConfig.gunItemStack(), Enchantments.PIERCING) + 1,
            allHits
        );

        if (shooter instanceof ServerPlayer player) {
            Human.MOD.networking()
                .sendToClient(
                    player,
                    new S2CGunRecoilPayload(accuracyShot.verticalKick(), accuracyShot.horizontalKick())
                );
        }

        return GunShootResult.SHOT;
    }

    private static Impact tracePellet(
        GunAttackConfig baseConfig,
        Vec3 direction,
        float damageMultiplier,
        List<GunHitResult> allHits
    ) {
        var shooter = baseConfig.shooter();
        var level = shooter.level();
        var config = new GunAttackConfig(
            baseConfig.gunConfig(),
            baseConfig.fireModeConfig(),
            shooter,
            baseConfig.gunItemStack(),
            damageMultiplier
        );
        var current = shooter.getEyePosition();
        var remainingDistance = (double) config.fireModeConfig().range();
        var hitEntities = new HashSet<UUID>();
        var remainingPierces = EnchantmentUtil.getLevel(level, config.gunItemStack(), Enchantments.PIERCING) + 1;
        Impact lastImpact = null;

        while (remainingDistance > TRACE_EPSILON && remainingPierces > 0) {
            var requestedEnd = current.add(direction.scale(remainingDistance));
            var blockHit = level.clip(new ClipContext(current, requestedEnd, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, shooter));
            var blockEnd = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : requestedEnd;
            var entityHit = findNearestEntityHit(level, shooter, current, blockEnd, hitEntities);

            if (entityHit != null) {
                var entity = entityHit.entity();
                var hitLocation = entityHit.location();
                hitEntities.add(entity.getUUID());
                var hitDistance = shooter.getEyePosition().distanceTo(hitLocation);
                var impactConfig = withDamageFalloff(config, hitDistance);
                var damageResult = EntityGunHitResultHandler.handle(
                    impactConfig,
                    entity,
                    hitEntities.size() - 1,
                    entityHit.limbHit()
                );
                allHits.add(new GunHitResult.Entity(entity.getUUID()));
                if (damageResult.lethal()) {
                    var burstCount = config.fireModeConfig().pelletCount() > 1 ? 24 : 18;
                    sendBloodBurst(level, shooter, entity, hitLocation, direction, burstCount);
                }
                lastImpact = new Impact(
                    hitLocation,
                    true,
                    Vec3.ZERO,
                    killFluidType(entity)
                );
                remainingPierces--;
                var traveled = current.distanceTo(hitLocation) + TRACE_EPSILON;
                current = hitLocation.add(direction.scale(TRACE_EPSILON));
                remainingDistance -= traveled;
                continue;
            }

            if (blockHit.getType() == HitResult.Type.BLOCK) {
                var impactConfig = withDamageFalloff(config, shooter.getEyePosition().distanceTo(blockHit.getLocation()));
                BlockGunHitResultHandler.handle(impactConfig, new GunHitResult.Block(blockHit.getBlockPos(), blockHit.getDirection()), 0);
                allHits.add(new GunHitResult.Block(blockHit.getBlockPos(), blockHit.getDirection()));
                return lastImpact == null
                    ? new Impact(blockHit.getLocation(), false, Vec3.atLowerCornerOf(blockHit.getDirection().getNormal()), 0)
                    : lastImpact;
            }

            return lastImpact == null ? Impact.miss(requestedEnd) : lastImpact;
        }

        return lastImpact == null ? Impact.miss(current) : lastImpact;
    }

    private static EntityTraceHit findNearestEntityHit(
        net.minecraft.world.level.Level level,
        LivingEntity shooter,
        Vec3 rayStart,
        Vec3 rayEnd,
        HashSet<UUID> ignored
    ) {
        EntityTraceHit nearest = null;
        var nearestDistance = Double.MAX_VALUE;
        var searchBounds = new AABB(rayStart, rayEnd).inflate(12.0D);
        for (
            var entity : level.getEntities(
                shooter,
                searchBounds,
                candidate -> !ignored.contains(candidate.getUUID())
                    && !MarineAllyUtil.isMarineAlly(shooter, candidate)
                    // Oct 5 - a marine firing at a xeno that is carrying a captive must not hit the captive riding on
                    // top of it (a hired player, a villager...). Marine shooters only: player gunfire is unchanged.
                    && !(shooter instanceof com.human.common.gameplay.entity.living.human.marine.Marine
                        && com.human.compatibility.avp_alien.AlienCaptives.isCarriedOff(candidate))
                    && (candidate.getType() == EntityType.END_CRYSTAL || BLibEntityPredicates.isAlive(candidate))
            )
        ) {
            // Limb volumes are a hit surface IN THEIR OWN RIGHT, not a refinement of a bounding-box hit. A
            // xenomorph's tail trails well outside its AABB, so testing limbs only after the box succeeded would
            // leave the tail permanently unshootable - which is exactly what testers reported.
            // Dec 1 - ⚠ A CHEAP BOX TEST FIRST. Limb volumes are built from the mob's animated pose, and the search
            // box above takes in everything within 12 blocks of the whole ray - so every shot posed the limbs of
            // every mob around it (a hive's worth, near one), hit or not. No limb reaches further from its mob's box
            // than this, so a mob the ray passes nowhere near is skipped before any posing.
            var size = Math.max(entity.getBbWidth(), entity.getBbHeight());
            var reach = Math.max(LIMB_REACH_MIN, size * LIMB_REACH_SCALE);

            var reachBox = entity.getBoundingBox().inflate(reach);

            // ⚠ clip() finds nothing when the ray STARTS inside the box - a point-blank shot - so that counts as near.
            if (!reachBox.contains(rayStart) && reachBox.clip(rayStart, rayEnd).isEmpty()) {
                continue;
            }

            var limbHit = entity instanceof LivingEntity living
                ? LimbHitboxRegistry.findNearest(living, rayStart, rayEnd).orElse(null)
                : null;
            var bodyBox = entity.getBoundingBox().inflate(0.3D);
            // Dec 1 - a mob pressed up against the muzzle has the ray starting inside its box, where clip() finds no
            // entry point: that is a hit where the ray starts.
            // Not the shooter's own mount or fellow rider: a rider's eyes can sit inside the mount's padded box, and
            // every shot would hit it. And only a mob IN FRONT of the muzzle: one pressed against the shooter's back
            // or side can have the eyes inside its padded box too, and must not take a shot aimed the other way.
            var pointBlank = bodyBox.contains(rayStart)
                && !shooter.isPassengerOfSameVehicle(entity)
                && entity.getBoundingBox().getCenter().subtract(rayStart).dot(rayEnd.subtract(rayStart)) > 0.0D;
            var bodyLocation = pointBlank ? rayStart : bodyBox.clip(rayStart, rayEnd).orElse(null);

            // Prefer the limb when there is one: the volumes are the authored geometry, the AABB is a crude box whose
            // entry point is almost always nearer than anything inside it. Nearest-wins would make every shot a body
            // shot. The box stays as the fallback so entities with no authored volumes still take bullets normally,
            // and so a shot that slips between volumes is not silently lost.
            var location = limbHit != null ? limbHit.location() : bodyLocation;

            if (location == null) {
                continue;
            }

            var distance = rayStart.distanceToSqr(location);
            if (distance < nearestDistance) {
                nearestDistance = distance;
                nearest = new EntityTraceHit(entity, location, limbHit);
            }
        }
        return nearest;
    }

    private static void sendBloodBurst(
        net.minecraft.world.level.Level level,
        LivingEntity shooter,
        Entity entity,
        Vec3 hitLocation,
        Vec3 direction,
        int burstCount
    ) {
        // Dec 1 - only to the players who have that spot loaded: this went to every player on the server, in every
        // dimension, for every kill - marines included.
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Human.MOD.networking()
            .sendToAllClientsTrackingChunk(
                serverLevel,
                net.minecraft.core.BlockPos.containing(hitLocation),
                new S2CGunKillEffectPayload(
                    hitLocation,
                    direction,
                    killFluidType(entity),
                    burstCount,
                    shooter.getRandom().nextInt()
                )
            );
    }

    /**
     * Blood types beyond red, acid and the blue strains. Oct 18 - [stated] "the yautja are red when they 'bleed' from
     * these attacks when it should be the same color as the blood on the ground" (it glows); "synthetics would bleed
     * white, and engineers when we add them would have a blue grey blood and goo mutants would have black blood or a
     * dark charcoal". Colours are in GunKillBloodEffect.colorFor.
     */
    static final int FLUID_SYNTHETIC = 2;

    static final int FLUID_YAUTJA = 5;

    static final int FLUID_ENGINEER = 6;

    static final int FLUID_BLACK_GOO = 7;

    /**
     * Data-driven blood types: {@code data/avp_human/tags/entity_type/blood/*.json}. A modpack (or a sibling mod) adds
     * a creature to the right tag and it bleeds the right colour, no code involved. Checked FIRST, so a tag always wins
     * over the name guesses below.
     */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> YAUTJA_BLOOD = bloodTag("yautja");

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> SYNTHETIC_BLOOD = bloodTag("synthetic");

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> ENGINEER_BLOOD = bloodTag("engineer");

    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> BLACK_GOO_BLOOD = bloodTag("black_goo");

    private static net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> bloodTag(String name) {
        return net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ENTITY_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_human", "blood/" + name)
        );
    }

    private static int killFluidType(net.minecraft.world.entity.Entity entity) {
        var type = entity.getType();

        if (entity instanceof LivingEntity) {
            if (type.is(YAUTJA_BLOOD)) {
                return FLUID_YAUTJA;
            }
            if (type.is(ENGINEER_BLOOD)) {
                return FLUID_ENGINEER;
            }
            if (type.is(BLACK_GOO_BLOOD)) {
                return FLUID_BLACK_GOO;
            }
            if (type.is(SYNTHETIC_BLOOD)) {
                return FLUID_SYNTHETIC;
            }
        }

        // Via the compat proxy, NOT a direct Alien reference: this method is on the firing path of every gun, and a
        // hard link to another mod's class here crashes anyone running avp_human without avp_alien.
        var strainFluid = HumanAlienBlood.fluidType(entity);
        if (strainFluid.isPresent()) {
            return strainFluid.getAsInt();
        }
        var key = entity.getType().builtInRegistryHolder().key().location();
        var namespace = key.getNamespace();
        var path = key.getPath();
        // By name, like every other case here, so avp_human needs nothing from avp_predator. Checked before the
        // keyword cases below, which a future yautja variant's name could otherwise trip.
        // ⚠ Living creatures only: avp_predator's yautja_grenade is a thrown projectile, and shooting one must not
        // spray yautja blood.
        if (namespace.equals("avp_predator") && path.contains("yautja") && entity instanceof LivingEntity) {
            return FLUID_YAUTJA;
        }
        // Engineers are not in the game yet: by name, so they bleed right the moment they are added.
        if (path.contains("engineer") && entity instanceof LivingEntity) {
            return FLUID_ENGINEER;
        }
        if (path.contains("irradiated")) {
            return 4;
        }
        if (path.contains("nether")) {
            return 3;
        }
        if (namespace.contains("alien") || path.contains("xenomorph") || path.contains("facehugger")) {
            return 1;
        }
        if (path.contains("android") || path.contains("synthetic") || path.contains("robot")) {
            return FLUID_SYNTHETIC;
        }
        return dataFluidType(entity);
    }

    /**
     * Nothing bleeds: sparks where the round lands, and no spray on a kill (a turret, a golem of no colour, a boat).
     */
    static final int FLUID_SPARKS = 8;

    /** The low 24 bits are the colour itself, from the creature's BLib blood type. */
    static final int FLUID_CUSTOM = 0x40000000;

    /** With {@link #FLUID_CUSTOM}: the blood glows. */
    static final int FLUID_CUSTOM_GLOW = 0x20000000;

    /** With {@link #FLUID_CUSTOM}: dry chips (bone), which fly and fall but leave no mark where they land. */
    static final int FLUID_CUSTOM_DRY = 0x10000000;

    /**
     * Dec 4 - every creature the cases above do not name takes its colour from its BLib blood type
     * ({@code data/<namespace>/blib_blood/*.json}), the same files the advanced blood reads. [stated] "Creatures from
     * the end should bleed purple like the end dragons fire. Currently while shooting them the bleed red ... Slimes
     * should bleed slime green and skeletons shouldn't bleed it should be like particles of bone color so wither
     * skeletons and the wither is black normal skeletons and other skeleton mobs white. No blood pools or drips for any
     * skeleton". The gun effects knew only red, the acids and the four tags, so everything else sprayed red.
     * <p>
     * A type that does not bleed but names a colour is thrown as dry chips of that colour; one that names none gives
     * sparks. The blood types are loaded on the server whether or not the advancedBlood game rule is on.
     * </p>
     */
    private static int dataFluidType(Entity entity) {
        // The dragon is shot through its parts, which are not living things themselves.
        var bleeder = entity instanceof net.minecraft.world.entity.boss.EnderDragonPart part ? part.parentMob : entity;

        if (!(bleeder instanceof LivingEntity)) {
            return FLUID_SPARKS;
        }

        var blood = com.blib.api.common.blood.v1.BLibBlood.typeOf(bleeder);

        if (!blood.bleeds()) {
            return blood.color() == com.blib.api.common.blood.v1.BloodType.RED.color()
                ? FLUID_SPARKS
                : FLUID_CUSTOM | FLUID_CUSTOM_DRY | (blood.color() & 0xFFFFFF);
        }

        if (blood.id().equals(com.blib.api.common.blood.v1.BloodType.RED_ID)) {
            return 0;
        }

        return FLUID_CUSTOM | (blood.glow() ? FLUID_CUSTOM_GLOW : 0) | (blood.color() & 0xFFFFFF);
    }

    private record Impact(
        Vec3 position,
        boolean entityImpact,
        Vec3 impactNormal,
        int fluidType
    ) {

        private boolean isMiss() {
            return !entityImpact && impactNormal.equals(Vec3.ZERO);
        }

        private boolean hasVisualImpact() {
            return !isMiss();
        }

        private static Impact miss(Vec3 position) {
            return new Impact(position, false, Vec3.ZERO, 0);
        }
    }

    /**
     * @param limbHit the limb volume struck, or null when the ray only met the entity's plain bounding box.
     */
    private record EntityTraceHit(
        Entity entity,
        Vec3 location,
        @Nullable LimbHitboxRegistry.Hit limbHit
    ) {}

    /**
     * How far from an impact a player can be and still be sent its effect, in blocks.
     * <p>
     * Nov 28 - this limit is what stops a server hang. The sight test below is a block ray from the VIEWER to the
     * impact, and a block ray reads every block on its way through {@code Level.getBlockState}, which LOADS (or
     * generates) any chunk that is not in memory. It ran for every player in the dimension, so one shot with players
     * thousands of blocks apart loaded hundreds of chunks per player on the server thread: long freezes, chunks piling
     * up in memory, and the watchdog crash of Nov 28 (22:02), whose stack ends in this method. Nobody can see a bullet
     * strike from further than this anyway.
     * </p>
     */
    private static final double IMPACT_EFFECT_RANGE = 96.0D;

    private static boolean canSeeImpact(ServerLevel level, ServerPlayer viewer, Impact impact) {
        if (!impact.entityImpact() && impact.impactNormal().equals(Vec3.ZERO)) {
            return false;
        }

        var eye = viewer.getEyePosition();
        var visiblePoint = impact.position().add(impact.impactNormal().scale(0.015D));

        // Never further than the chunks the server keeps around this player, whatever its view distance is set to.
        var range = Math.min(IMPACT_EFFECT_RANGE, Math.max(16.0D, (level.getServer().getPlayerList().getViewDistance() - 1) * 16.0D));
        if (eye.distanceToSqr(visiblePoint) > range * range) {
            return false;
        }

        // Belt and braces: the ray must start and end in chunks that are already in memory.
        if (
            !level.hasChunkAt(net.minecraft.core.BlockPos.containing(eye)) || !level.hasChunkAt(
                net.minecraft.core.BlockPos.containing(visiblePoint)
            )
        ) {
            return false;
        }

        var obstruction = level.clip(new ClipContext(eye, visiblePoint, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        return obstruction.getType() != HitResult.Type.BLOCK
            || obstruction.getLocation().distanceToSqr(eye) >= visiblePoint.distanceToSqr(eye) - 0.001D;
    }

    private static GunAttackConfig withDamageFalloff(GunAttackConfig config, double distance) {
        var fireMode = config.fireModeConfig();
        var startDistance = fireMode.range() * fireMode.damageFalloffStartFraction();
        var falloffSpan = Math.max(0.001D, fireMode.range() - startDistance);
        var progress = Math.clamp((distance - startDistance) / falloffSpan, 0.0D, 1.0D);
        var multiplier = (float) (1.0D - ((1.0D - fireMode.minimumDamageMultiplier()) * progress));
        return new GunAttackConfig(
            config.gunConfig(),
            fireMode,
            config.shooter(),
            config.gunItemStack(),
            config.damageMultiplier() * multiplier
        );
    }

}
