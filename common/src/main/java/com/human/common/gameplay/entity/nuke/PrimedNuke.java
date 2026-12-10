package com.human.common.gameplay.entity.nuke;

import com.human.common.property.HumanProperties;
import com.human.common.property.HumanPropertyAccess;
import com.human.common.registry.init.HumanBlocks;
import com.human.common.registry.init.HumanEntityTypes;
import com.human.util.NuclearExplosionUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class PrimedNuke extends Entity {

    private static final EntityDataAccessor<Integer> DATA_FUSE_ID = SynchedEntityData.defineId(PrimedNuke.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<BlockState> DATA_BLOCK_STATE_ID = SynchedEntityData.defineId(
        PrimedNuke.class,
        EntityDataSerializers.BLOCK_STATE
    );

    public PrimedNuke(EntityType<? extends Entity> entityType, Level level) {
        super(entityType, level);
        this.noCulling = true;
    }

    public PrimedNuke(Level level) {
        this(HumanEntityTypes.NUKE.get(), level);
    }

    public void setFuse(int i) {
        entityData.set(DATA_FUSE_ID, i);
    }

    public int getFuse() {
        return entityData.get(DATA_FUSE_ID);
    }

    public void setBlockState(BlockState blockState) {
        entityData.set(DATA_BLOCK_STATE_ID, blockState);
    }

    public BlockState getBlockState() {
        return entityData.get(DATA_BLOCK_STATE_ID);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_FUSE_ID, 80);
        builder.define(DATA_BLOCK_STATE_ID, HumanBlocks.NUKE_BLOCK.get().defaultBlockState());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compoundTag) {
        setFuse(compoundTag.getShort("fuse"));

        if (compoundTag.contains("block_state", 10)) {
            setBlockState(
                NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), compoundTag.getCompound("block_state"))
            );
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compoundTag) {
        compoundTag.putShort("fuse", (short) getFuse());
        compoundTag.put("block_state", NbtUtils.writeBlockState(getBlockState()));
    }

    @Override
    protected @NotNull Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected double getDefaultGravity() {
        return 0.04;
    }

    /**
     * Ticks between the fuse running out and the blast (one second). The entity stays, frozen in place and not drawn,
     * until then: it used to be discarded at once with the blast queued, so a save and quit (or a crash) in that second
     * lost the nuke. Its fuse, now below zero, is saved, so a reload goes on counting.
     */
    private static final int DETONATION_DELAY_TICKS = 20;

    @Override
    public void tick() {
        var level = level();
        var fuseValue = getFuse() - 1;

        if (fuseValue >= 0) {
            applyGravity();
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(0.98));
        }

        setFuse(fuseValue);

        if (fuseValue <= 0 && !level.isClientSide && level instanceof ServerLevel serverLevel) {
            if (!isNukeEnabled(serverLevel)) {
                discard();
                return;
            }

            if (fuseValue <= -DETONATION_DELAY_TICKS) {
                discard();

                var explosion = NuclearExplosionUtil.createNuclearExplosion(
                    serverLevel,
                    blockPosition().getCenter(),
                    NuclearExplosionUtil.RADIUS,
                    NuclearExplosionUtil.MAX_KNOCKBACK
                );

                explosion.explode();
            }
        } else if (fuseValue > 0 && tickCount % 20 == 0) {
            // TODO: Change to custom sound
            level.playSound(null, blockPosition(), SoundEvents.SMOKER_SMOKE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    public boolean isNukeEnabled(ServerLevel serverLevel) {
        if (serverLevel.getServer().isDedicatedServer()) {
            return HumanPropertyAccess.INSTANCE.get(HumanProperties.Blocks.Nuke.ENABLED);
        }

        return true;
    }
}
