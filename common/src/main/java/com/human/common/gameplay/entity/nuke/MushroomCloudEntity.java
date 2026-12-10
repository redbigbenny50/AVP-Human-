package com.human.common.gameplay.entity.nuke;

import com.human.common.registry.init.HumanEntityTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

public class MushroomCloudEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_RADIUS = SynchedEntityData.defineId(
        MushroomCloudEntity.class,
        EntityDataSerializers.INT
    );

    private static final EntityDataAccessor<Long> DATA_SEED = SynchedEntityData.defineId(
        MushroomCloudEntity.class,
        EntityDataSerializers.LONG
    );

    private static final EntityDataAccessor<Integer> DATA_DURATION = SynchedEntityData.defineId(
        MushroomCloudEntity.class,
        EntityDataSerializers.INT
    );

    /**
     * The game time the cloud was born, synced, so its age is the same on the server and on every client and carries
     * across a save: the age was the entity's tick count, which restarts at 0 on every load or when a player first sees
     * it, so a relog replayed the whole 45 s cloud from the flash. Long.MIN_VALUE until set.
     */
    private static final EntityDataAccessor<Long> DATA_BORN = SynchedEntityData.defineId(
        MushroomCloudEntity.class,
        EntityDataSerializers.LONG
    );

    public MushroomCloudEntity(EntityType<? extends Entity> entityType, Level level) {
        super(entityType, level);
        noCulling = true;
        setNoGravity(true);
    }

    public MushroomCloudEntity(Level level, double x, double y, double z) {
        super(HumanEntityTypes.MUSHROOM_CLOUD.get(), level);
        noCulling = true;
        setNoGravity(true);
        setPos(x, y, z);
    }

    public void configure(int radius, long seed, int durationTicks) {
        entityData.set(DATA_RADIUS, Math.max(16, radius));
        entityData.set(DATA_SEED, seed);
        entityData.set(DATA_DURATION, Math.max(20, durationTicks));

        if (entityData.get(DATA_BORN) == Long.MIN_VALUE) {
            entityData.set(DATA_BORN, level().getGameTime());
        }
    }

    /** Ticks since the cloud was born; the tick count for a cloud with no birth time. */
    public int age() {
        var born = entityData.get(DATA_BORN);

        if (born == Long.MIN_VALUE) {
            return tickCount;
        }

        return (int) Math.max(0L, Math.min(Integer.MAX_VALUE, level().getGameTime() - born));
    }

    public int getRadius() {
        return entityData.get(DATA_RADIUS);
    }

    public long getSeed() {
        return entityData.get(DATA_SEED);
    }

    public int getDurationTicks() {
        return entityData.get(DATA_DURATION);
    }

    public float getProgress(float partialTick) {
        return Math.min(1.0F, (age() + partialTick) / Math.max(1.0F, getDurationTicks()));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        var renderDistance = Math.max(1600.0D, getRadius() * 16.0D);
        return distance <= renderDistance * renderDistance;
    }

    @Override
    public @NotNull AABB getBoundingBoxForCulling() {
        var radius = Math.max(32.0D, getRadius() * 1.75D);
        var height = Math.max(96.0D, getRadius() * 1.8D);
        return new AABB(
            getX() - radius,
            getY() - Math.max(8.0D, getRadius() * 0.12D),
            getZ() - radius,
            getX() + radius,
            getY() + height,
            getZ() + radius
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (age() >= getDurationTicks()) {
            remove(RemovalReason.DISCARDED);
        }
    }

    @Override
    protected void defineSynchedData(@NotNull SynchedEntityData.Builder builder) {
        builder.define(DATA_RADIUS, 128);
        builder.define(DATA_SEED, 0L);
        builder.define(DATA_DURATION, 20 * 45);
        builder.define(DATA_BORN, Long.MIN_VALUE);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag compound) {
        configure(
            compound.contains("radius") ? compound.getInt("radius") : 128,
            compound.getLong("seed"),
            compound.contains("duration") ? compound.getInt("duration") : 20 * 45
        );

        // Carries on from where it was, rather than starting over.
        if (compound.contains("age")) {
            entityData.set(DATA_BORN, level().getGameTime() - compound.getInt("age"));
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag compound) {
        compound.putInt("radius", getRadius());
        compound.putLong("seed", getSeed());
        compound.putInt("duration", getDurationTicks());
        compound.putInt("age", age());
    }
}
