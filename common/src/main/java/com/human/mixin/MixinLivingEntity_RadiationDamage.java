package com.human.mixin;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.common.gameplay.effect.RadiationLevel;
import com.human.common.gameplay.effect.RadiationStatusEffect;
import com.human.common.model.RadiationExposure;
import com.human.common.registry.init.HumanMobEffects;
import com.human.common.registry.tag.HumanBlockTags;
import com.human.common.registry.tag.HumanEntityTypeTags;
import com.human.util.HumanPredicates;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The radiation exposure manager: turns time spent in radiation into a rising sickness level.
 * <p>
 * Sources ({@code MixinItem_GiveRads}, {@code MixinLivingEntity_NukedRadiation}, placed blocks) mark the entity each
 * tick they are present. This accumulates that exposure, derives a {@link RadiationLevel}, mirrors it onto the visible
 * effect and applies the level's damage. Exposure climbs a level per 60 s and falls a level per 90 s once clean.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_RadiationDamage extends Entity implements RadiationExposure {

    @Unique
    private static final String NBT_RADIATION_EXPOSURE = "radiationExposure";

    /** How far a placed radiation source reaches. Kept short: the proximity scan's cost grows with the cube of this. */
    @Unique
    private static final int BLOCK_SCAN_RADIUS = 3;

    /** Ticks between proximity scans. The result is cached and re-applied every tick in between. */
    @Unique
    private static final int BLOCK_SCAN_INTERVAL_TICKS = 20;

    /** Cached strength of nearby placed sources, refreshed by the scan and re-marked every tick until then. */
    @Unique
    private int avp_human$nearbyBlockRate = 0;

    /** Accumulated exposure, persisted. See {@link RadiationLevel} for the units. */
    @Unique
    private int avp_human$radiationExposure = 0;

    /**
     * The strongest source rate marked this tick, consumed and cleared every tick. Deliberately NOT persisted - sources
     * re-mark themselves while they are present, so a reload simply re-detects them.
     */
    @Unique
    private int avp_human$radiationSourceRate = 0;

    protected MixinLivingEntity_RadiationDamage(EntityType<?> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    public int avp_human$getRadiationExposure() {
        return avp_human$radiationExposure;
    }

    @Override
    public void avp_human$setRadiationExposure(int exposure) {
        avp_human$radiationExposure = Math.max(0, Math.min(RadiationLevel.MAX_EXPOSURE, exposure));
    }

    @Override
    public void avp_human$addRadiationExposure(int amount) {
        avp_human$setRadiationExposure(avp_human$radiationExposure + amount);
    }

    @Override
    public void avp_human$markRadiationSource(int rate) {
        avp_human$radiationSourceRate = Math.max(avp_human$radiationSourceRate, rate);
    }

    @Inject(at = @At("TAIL"), method = "addAdditionalSaveData")
    private void avp_human$saveRadiationData(CompoundTag tag, CallbackInfo ci) {
        if (avp_human$radiationExposure > 0) {
            tag.putInt(NBT_RADIATION_EXPOSURE, avp_human$radiationExposure);
        }
    }

    @Inject(at = @At("TAIL"), method = "readAdditionalSaveData")
    private void avp_human$loadRadiationData(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains(NBT_RADIATION_EXPOSURE)) {
            avp_human$radiationExposure = tag.getInt(NBT_RADIATION_EXPOSURE);
        }
    }

    @Inject(at = @At("HEAD"), method = "tick")
    private void avp_human$tickRadiation(CallbackInfo ci) {
        var self = LivingEntity.class.cast(this);

        if (self.level().isClientSide()) {
            return;
        }

        // Placed sources: rescan occasionally and re-apply the cached answer in between, so standing beside hot
        // blocks irradiates you without a per-tick block search.
        if (self instanceof Player) {
            if (self.tickCount % BLOCK_SCAN_INTERVAL_TICKS == 0) {
                avp_human$nearbyBlockRate = avp_human$scanNearbyRadioactiveBlocks(self);
            }

            if (avp_human$nearbyBlockRate > 0) {
                avp_human$markRadiationSource(avp_human$nearbyBlockRate);
            }
        }

        // Consume this tick's source marks whatever happens next, so a stale flag can never carry over.
        var sourceRate = avp_human$radiationSourceRate;
        avp_human$radiationSourceRate = 0;

        // Entities that do not get irradiated (xenomorphs, undead, the invulnerable) shed any contamination outright
        // rather than decaying it.
        if (self.getType().is(HumanEntityTypeTags.RADIATION_RESISTANT) || BLibEntityPredicates.isInvulnerable(self)) {
            if (avp_human$radiationExposure > 0) {
                avp_human$radiationExposure = 0;
                self.removeEffect(HumanMobEffects.getRadiationHolder());
            }
            return;
        }

        // A full radiation-resistant suit stops exposure climbing; it is protection, not decontamination, so anything
        // already accumulated still decays off.
        if (sourceRate > 0 && HumanPredicates.canBeIrradiated(self)) {
            avp_human$radiationExposure = Math.min(
                RadiationLevel.MAX_EXPOSURE,
                avp_human$radiationExposure + RadiationLevel.GAIN_PER_TICK * sourceRate
            );
        } else if (avp_human$radiationExposure > 0) {
            avp_human$radiationExposure = Math.max(0, avp_human$radiationExposure - RadiationLevel.DECAY_PER_TICK);
        }

        // Absorb foreign doses (grenade cloud, irradiated acid, commands, other mods) into the counter so every path
        // feeds it. Never our own ambient readout: absorbing that would stop the counter decaying past a level
        // boundary. An entity that cannot be irradiated (e.g. a full suit) has the dose removed instead.
        var existing = self.getEffect(HumanMobEffects.getRadiationHolder());

        if (existing != null && !existing.isAmbient()) {
            if (HumanPredicates.canBeIrradiated(self)) {
                avp_human$radiationExposure = Math.max(
                    avp_human$radiationExposure,
                    Math.min(RadiationLevel.MAX_EXPOSURE, existing.getAmplifier() * RadiationLevel.UNITS_PER_LEVEL + 1)
                );
            } else {
                self.removeEffect(HumanMobEffects.getRadiationHolder());
            }
        }

        var radiationLevel = RadiationLevel.byExposure(avp_human$radiationExposure);

        if (radiationLevel == RadiationLevel.NONE) {
            if (self.hasEffect(HumanMobEffects.getRadiationHolder())) {
                self.removeEffect(HumanMobEffects.getRadiationHolder());
            }
            return;
        }

        avp_human$syncRadiationEffect(self, radiationLevel);
        radiationLevel.applySideEffects(self);

        if (radiationLevel.isHarmful() && self.tickCount % radiationLevel.damageIntervalTicks() == 0) {
            self.hurt(RadiationStatusEffect.createRadiationDamageSource(self), radiationLevel.damage());
        }
    }

    /**
     * The strength of placed radiation sources around the entity, or zero. Kept cheap: players only, once every
     * {@link #BLOCK_SCAN_INTERVAL_TICKS} ticks with the answer cached, a short {@link #BLOCK_SCAN_RADIUS}, and an early
     * exit at the strongest possible source.
     */
    @Unique
    private int avp_human$scanNearbyRadioactiveBlocks(LivingEntity self) {
        var level = self.level();
        var origin = self.blockPosition();
        var strongest = 0;

        for (
            var pos : BlockPos.betweenClosed(
                origin.offset(-BLOCK_SCAN_RADIUS, -BLOCK_SCAN_RADIUS, -BLOCK_SCAN_RADIUS),
                origin.offset(BLOCK_SCAN_RADIUS, BLOCK_SCAN_RADIUS, BLOCK_SCAN_RADIUS)
            )
        ) {
            var state = level.getBlockState(pos);

            if (!state.is(HumanBlockTags.HIGHLY_RADIOACTIVE_BLOCKS) && !state.is(HumanBlockTags.RADIOACTIVE_BLOCKS)) {
                continue;
            }

            // With the radioactiveItems rule off, player-placed radioactive blocks give nothing; natural ore and nuke
            // trinitite still count (RadiatedBlock.isSilenced). Server-side only.
            if (
                level instanceof net.minecraft.server.level.ServerLevel serverLevel
                    && com.human.common.gameplay.block.RadiatedBlock.isSilenced(serverLevel, pos, state)
            ) {
                continue;
            }

            if (state.is(HumanBlockTags.HIGHLY_RADIOACTIVE_BLOCKS)) {
                return 4;
            }

            if (strongest == 0 && state.is(HumanBlockTags.RADIOACTIVE_BLOCKS)) {
                strongest = 2;
            }
        }

        return strongest;
    }

    /**
     * Keeps the visible effect in step with the exposure level; it is a readout of the counter, re-applied when the
     * level changes or the display would lapse.
     */
    @Unique
    private void avp_human$syncRadiationEffect(LivingEntity self, RadiationLevel radiationLevel) {
        var holder = HumanMobEffects.getRadiationHolder();
        var current = self.getEffect(holder);

        if (current != null && current.getAmplifier() == radiationLevel.amplifier() && current.getDuration() > 40) {
            return;
        }

        self.addEffect(new MobEffectInstance(holder, 100, radiationLevel.amplifier(), true, false, true));
    }
}
