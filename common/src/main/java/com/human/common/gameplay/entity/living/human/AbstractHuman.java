package com.human.common.gameplay.entity.living.human;

import com.blib.api.common.data_sync.v1.DataAccessor;
import com.blib.api.common.data_sync.v1.model.DataUser;
import com.blib.api.common.entity.v1.MovementAnalyzer;
import com.human.common.registry.init.HumanDataSyncKeys;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractHuman extends PathfinderMob implements DataUser {

    /**
     * The water cost humans path with: cheap, so they cross a pond rather than walk around it (vanilla's default is 8).
     * Following a leader drops it to 0 for a while; Marine.tick puts this back (see Marine.markFollowingLeader).
     */
    public static final float DEFAULT_WATER_MALUS = 0.5F;

    public static final int MAX_IDLE_TIME_IN_TICKS = 12 * 20;

    public static final int MIN_IDLE_TIME_IN_TICKS = 7 * 20;

    public final DataAccessor<Integer> beardVariant;

    public final DataAccessor<Integer> eyeColor;

    public final DataAccessor<Integer> hairColor;

    public final DataAccessor<Integer> hairVariant;

    public final DataAccessor<Boolean> isMale;

    public final DataAccessor<Integer> skinColor;

    /** Which wall a pit scramble faces (Direction 2D value), or -1. Written by HumanWallScramble only. */
    public final DataAccessor<Integer> scrambleDirection;

    public final DataAccessor<Integer> ticksUntilBored;

    protected final MovementAnalyzer movementAnalyzer;

    private final HumanWaterMovement waterMovement;

    private final HumanFeatureManager humanFeatureManager;

    public AbstractHuman(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);

        this.beardVariant = new DataAccessor<>(this, HumanDataSyncKeys.MARINE_BEARD_VARIANT.get());
        this.eyeColor = new DataAccessor<>(this, HumanDataSyncKeys.MARINE_EYE_COLOR.get());
        this.hairColor = new DataAccessor<>(this, HumanDataSyncKeys.MARINE_HAIR_COLOR.get());
        this.hairVariant = new DataAccessor<>(this, HumanDataSyncKeys.MARINE_HAIR_VARIANT.get());
        this.isMale = new DataAccessor<>(this, HumanDataSyncKeys.MARINE_IS_MALE.get());
        this.skinColor = new DataAccessor<>(this, HumanDataSyncKeys.MARINE_SKIN_COLOR.get());
        this.scrambleDirection = new DataAccessor<>(this, HumanDataSyncKeys.HUMAN_SCRAMBLE_DIRECTION.get());

        this.movementAnalyzer = new MovementAnalyzer(this);
        this.waterMovement = new HumanWaterMovement(this);

        // Lets the pathfinder plan routes through closed doors.
        if (getNavigation() instanceof GroundPathNavigation groundPathNavigation) {
            groundPathNavigation.setCanOpenDoors(true);
        }

        // Vanilla's villager door goal actually opens doors in the path and closes them behind (the line above only
        // plans
        // through them). Added in the shared constructor, not registerGoals, so no human type can lose it; it runs
        // alongside
        // GOAP. Works on any hand-openable door, including every avp_human metal door (copper door type).
        this.goalSelector.addGoal(2, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));

        // Colonists, marines and W-Y troops sleep in free bunks at night; added here like the door goal so every type
        // gets it.
        this.goalSelector.addGoal(3, new BunkSleepGoal(this));

        setPathfindingMalus(PathType.WATER, DEFAULT_WATER_MALUS);
        getNavigation().setCanFloat(true);
        this.humanFeatureManager = new HumanFeatureManager(this);

        this.ticksUntilBored = new DataAccessor<>(this, HumanDataSyncKeys.MARINE_TICKS_UNTIL_BORED.get());
    }

    public abstract void runAttackAnimations();

    @Override
    public int getAmbientSoundInterval() {
        return 120;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return SoundEvents.EMPTY;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.GENERIC_DEATH;
    }

    @Override
    protected SoundEvent getHurtSound(@NotNull DamageSource damageSource) {
        return SoundEvents.GENERIC_HURT;
    }

    @Override
    public void tick() {
        super.tick();
        movementAnalyzer.tick();

        if (!level().isClientSide()) {
            ticksUntilBored.set(Math.max(ticksUntilBored.get() - 1, 0));

            if (level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                tickBunkClaim(serverLevel);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Bunks: colonists, marines and W-Y troops sleep in free bunks at night
    // ------------------------------------------------------------------------------------------------------------

    /** Night runs from here to the end of the day, as for colonists. */
    private static final long BUNK_TIME_FROM = 12000L;

    /** The bunk sleeping block this human has claimed, or null. Saved. */
    private @org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos bunkPos;

    private int bunkScanCooldown;

    /** True while the bunk goal runs - a GOAP human pauses its agent then (see isBunking). */
    private boolean bunking;

    /** Woken by danger: no new attempt to sleep before this game time. */
    private long bunkWakeUntil;

    public @org.jetbrains.annotations.Nullable net.minecraft.core.BlockPos getBunkPos() {
        return bunkPos;
    }

    /** Heading to a bunk or asleep in one - a GOAP human pauses its agent meanwhile, so the two never fight. */
    public boolean isBunking() {
        return bunking;
    }

    void setBunking(boolean bunking) {
        this.bunking = bunking;
    }

    long bunkWakeUntil() {
        return bunkWakeUntil;
    }

    /** Woken by danger: gets up and waits a while before trying to sleep again. */
    void wakeFromBunk() {
        bunkWakeUntil = level().getGameTime() + BunkSleepGoal.WAKE_COOLDOWN_TICKS;

        if (isSleeping()) {
            stopSleeping();
        }
    }

    /** Night, in a dimension where beds work (never the Nether or the End). */
    public boolean isBunkTime() {
        if (!level().dimensionType().bedWorks()) {
            return false;
        }

        return level().getDayTime() % 24000L >= BUNK_TIME_FROM;
    }

    /** Whether this human wants a bunk at all. A colonist with a real bed does not. */
    public boolean wantsBunk() {
        return true;
    }

    /** Whether this human may go to bed right now: nothing to fight, not hurt in the last ten seconds. */
    public boolean mayUseBunkNow() {
        return getTarget() == null && tickCount - getLastHurtByMobTimestamp() > 200;
    }

    /** Claims the nearest free bunk when this human wants one; drops a claim on a bunk that is gone. */
    private void tickBunkClaim(net.minecraft.server.level.ServerLevel level) {
        if (--bunkScanCooldown > 0) {
            return;
        }

        bunkScanCooldown = 100 + getRandom().nextInt(100);

        if (bunkPos != null) {
            var gone = level.isLoaded(bunkPos) && !com.human.common.gameplay.cosmetic.CosmeticBunks.isBunkBed(level, bunkPos);

            if (gone || !wantsBunk()) {
                bunkPos = null;
            }

            return;
        }

        if (wantsBunk()) {
            bunkPos = com.human.common.gameplay.cosmetic.CosmeticBunks.findFree(level, blockPosition(), this);
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag compound) {
        super.addAdditionalSaveData(compound);

        if (bunkPos != null) {
            compound.put("CosmeticBunk", net.minecraft.nbt.NbtUtils.writeBlockPos(bunkPos));
        }
    }

    /**
     * Water behaviour lives in {@link HumanWaterMovement}; read its class note before touching anything here.
     * {@code customServerAiStep} runs inside vanilla's final {@code serverAiStep} before {@code jumpControl.tick()}, so
     * a jump queued any later is a tick late.
     */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        waterMovement.tick();
        // After the water movement, so a scramble's velocity is the one the travel step uses this tick.
        HumanWallScramble.tick(this);
    }

    /**
     * Server side only. The swimming flag and pose are synced, and vanilla's client version (always false for a mob)
     * would clear the flag locally every tick.
     */
    @Override
    public void updateSwimming() {
        if (!level().isClientSide) {
            waterMovement.updateSwimming();
        }
    }

    /**
     * A human is a player in every way that matters, so it gets the player's swimming box: 0.6 wide and tall, eyes at
     * 0.4. That is what lets it swim through a one-block gap and crawl under a low ceiling the way a player can.
     */
    @Override
    protected @NotNull EntityDimensions getDefaultDimensions(@NotNull Pose pose) {
        if (pose == Pose.SWIMMING) {
            return EntityDimensions.scalable(0.6F, 0.6F).withEyeHeight(0.4F).scale(getAgeScale());
        }

        return super.getDefaultDimensions(pose);
    }

    /**
     * The entity this human mirrors in the water, or null to act on its own. A marine returns its allegiance (the
     * hiring player or its squad leader).
     */
    public @Nullable LivingEntity getWaterMovementLeaderOrNull() {
        return null;
    }

    public HumanWaterMovement getWaterMovement() {
        return waterMovement;
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag compound) {
        super.readAdditionalSaveData(compound);
        resetTicksUntilBored();
        bunkPos = net.minecraft.nbt.NbtUtils.readBlockPos(compound, "CosmeticBunk").orElse(null);
    }

    /**
     * After the human's own drops, its head (see {@link com.human.common.gameplay.head.HumanHeadDrops}). Vanilla calls
     * this only when the mob drops loot at all, with its own "killed by a player" flag.
     */
    @Override
    protected void dropCustomDeathLoot(
        @NotNull net.minecraft.server.level.ServerLevel level,
        @NotNull DamageSource source,
        boolean recentlyHit
    ) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        com.human.common.gameplay.head.HumanHeadDrops.dropHead(level, this, source, recentlyHit);
    }

    public HumanFeatureManager getHumanFeatureManager() {
        return humanFeatureManager;
    }

    public Integer getBeardVariantOrNull() {
        return isMale.get()
            ? beardVariant.get()
            : null;
    }

    public void setBeardVariant(int variantIndex) {
        if (!isMale.get()) {
            return;
        }

        beardVariant.set(variantIndex);
    }

    public int getTicksUntilBored() {
        return ticksUntilBored.get();
    }

    public void resetTicksUntilBored() {
        this.ticksUntilBored.set(getRandom().nextIntBetweenInclusive(MIN_IDLE_TIME_IN_TICKS, MAX_IDLE_TIME_IN_TICKS));
    }

    /** avp_alien's parasites (facehuggers of every strain), by tag id - no compile dependency on avp_alien. */
    private static final net.minecraft.tags.TagKey<net.minecraft.world.entity.EntityType<?>> ALIEN_PARASITES =
        net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ENTITY_TYPE,
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("avp_alien", "parasites")
        );

    /**
     * Whether a facehugger is on this human's face. avp_alien only switches a hugged mob's AI off once the embryo takes
     * hold, and a marine's fieldcraft runs outside that AI, so Marine.tick and MarineTargetScan check this to stop
     * firing.
     */
    public static boolean isFacehugged(net.minecraft.world.entity.Entity human) {
        for (var passenger : human.getPassengers()) {
            if (passenger.getType().is(ALIEN_PARASITES)) {
                return true;
            }
        }
        return false;
    }
}
