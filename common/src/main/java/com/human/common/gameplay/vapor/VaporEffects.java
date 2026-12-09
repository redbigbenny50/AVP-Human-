package com.human.common.gameplay.vapor;

import com.human.common.gameplay.acid.AcidEffects;
import com.human.common.gameplay.fluid.CryoFreezing;
import com.human.common.gameplay.freeze.FrozenSolid;
import com.human.common.registry.init.HumanMobEffects;
import com.human.common.registry.key.HumanDamageTypeKeys;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * Where each vapor's effect lives; the distributor's fog, the chem thrower's blast and its cloud all call
 * {@link #apply}. Each vapor acts like its liquid on whatever stands in it: CRYO like cryofluid ({@link CryoFreezing}),
 * INFERNIUM like lava, ACIDIUM / NETHER ACIDIUM like xeno acid ({@link AcidEffects}), IRRADIUM freezes like cryo and
 * irradiates. Vapor damage types bypass armour (not enchantments or Resistance), ordinary boots do not soak acid mist,
 * and thin vapor lands by chance. Callers pass how many ticks a call stands for, so per-tick parts scale to match.
 */
public final class VaporEffects {

    /** Who released the vapor - the cryomist rule only applies to the gun. */
    public enum Origin {
        CHEM_THROWER,
        DISTRIBUTOR
    }

    /** Lava's own numbers. */
    private static final float LAVA_DAMAGE = 4.0F;

    private static final float LAVA_IGNITE_SECONDS = 15.0F;

    /** The gun's cryomist: frost added each tick of spraying, so a sprayed player visibly ices over. */
    private static final int CRYOMIST_FROST_PER_TICK = 6;

    /**
     * The chem thrower's cryomist hits for cryofluid's damage plus one; the distributor's fog keeps cryofluid's own.
     */
    private static final float CRYOMIST_DAMAGE = CryoFreezing.DAMAGE + 1.0F;

    private static final TagKey<Item> ACID_IMMUNE_ITEMS = TagKey.create(
        Registries.ITEM,
        ResourceLocation.fromNamespaceAndPath("avp_alien", "acid_immune")
    );

    private static final TagKey<EntityType<?>> ACID_IMMUNE_ENTITIES = TagKey.create(
        Registries.ENTITY_TYPE,
        ResourceLocation.fromNamespaceAndPath("avp_alien", "acid_immune")
    );

    private VaporEffects() {}

    /**
     * @param level    the server level
     * @param kind     which vapor
     * @param target   the living thing in it
     * @param strength 0-1 - how strong the vapor is where the target is
     * @param source   who released it (the chem thrower's shooter), or null for a distributor
     * @param origin   which machine
     * @param ticks    how many ticks this call stands for (1 for every tick)
     */
    public static void apply(
        ServerLevel level,
        VaporKind kind,
        LivingEntity target,
        float strength,
        @Nullable Entity source,
        Origin origin,
        int ticks
    ) {
        apply(level, kind, target, strength, source, origin, ticks, 1.0F);
    }

    /**
     * As above, with a potency (the chem thrower's POWER enchantment, {@code ChemCone.potency}; 1 for a distributor)
     * that multiplies the damage and how fast the freeze meter climbs.
     */
    public static void apply(
        ServerLevel level,
        VaporKind kind,
        LivingEntity target,
        float strength,
        @Nullable Entity source,
        Origin origin,
        int ticks,
        float potency
    ) {
        if (strength <= 0.0F || !target.isAlive() || target == source || target.isSpectator()) {
            return;
        }

        if (target instanceof Player player && player.isCreative()) {
            return;
        }

        // Irradium freezes exactly as cryo does, and irradiates on top.
        var freezes = kind == VaporKind.CRYO || kind == VaporKind.IRRADIUM;

        // Irradium is not gated on acid immunity: it is cryo that irradiates, not an acid. Cryo immunities still apply
        // through
        // FrozenSolid.isImmune, and the radiation effect decides who it reaches.

        // Eggs: any cryo freezes them solid at once (nether eggs die) with no damage, since a hurt egg opens. An egg
        // already
        // frozen goes the usual way below (thaw clock reset), and a frozen nether egg is not killed by that.
        if (
            freezes
                && !com.human.common.gameplay.freeze.FrozenSolid.isFrozen(target)
                && com.human.common.gameplay.freeze.FrozenSolid.reactsOnContact(target)
        ) {
            com.human.common.gameplay.freeze.FrozenSolid.tryFreeze(target);

            if (kind == VaporKind.IRRADIUM) {
                irradiate(target, ticks);
            }

            return;
        }

        if (freezes && origin == Origin.CHEM_THROWER) {
            // The gun's concentrated freeze: straight damage, freeze solid, thaw reset - never thinned by chance.
            cryomist(level, target, strength, source, ticks, potency);

            if (kind == VaporKind.IRRADIUM) {
                irradiate(target, ticks);
            }

            return;
        }

        // Thin vapor catches less often - patchy edges, a certain middle.
        if (level.random.nextFloat() >= strength) {
            return;
        }

        switch (kind) {
            case CRYO -> cryofluid(level, target, source, ticks, potency);
            case INFERNIUM -> lava(level, target, source, potency);
            case ACIDIUM -> acid(level, target, source, ticks, false, potency);
            case NETHER_ACIDIUM -> acid(level, target, source, ticks, true, potency);
            case IRRADIUM -> {
                cryofluid(level, target, source, ticks, potency);
                irradiate(target, ticks);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Cryo
    // ------------------------------------------------------------------------------------------------------------

    /** Cryofluid, rule for rule (CryoFreezing.tick), scaled to the ticks this call stands for. */
    private static void cryofluid(ServerLevel level, LivingEntity target, @Nullable Entity source, int ticks, float potency) {
        var damage = damageSource(level, HumanDamageTypeKeys.CRYO_VAPOR, source);

        // FrozenSolid.isImmune, not just the vapor's damage type: the alien strain rules refuse CRYOFLUID damage, and
        // that is
        // how their cryo immunity reaches the vapor.
        if (FrozenSolid.isImmune(target) || target.isInvulnerableTo(damage)) {
            return;
        }

        // Already frozen solid: the fog only resets the thaw timer, never more damage, so frozen specimens are not
        // ground down.
        if (FrozenSolid.isFrozen(target)) {
            FrozenSolid.keepFrozen(target);
            return;
        }

        // Cryofluid puts fires out, on anyone it touches too.
        target.clearFire();

        var add = Math.round(CryoFreezing.FREEZE_PER_TICK * ticks * potency);
        var required = target.getTicksRequiredToFreeze();
        target.setTicksFrozen(Math.min(required + CryoFreezing.FREEZE_PER_TICK, target.getTicksFrozen() + add));

        if (target.isFullyFrozen() && dueThisCall(target, CryoFreezing.DAMAGE_INTERVAL_TICKS, ticks)) {
            target.hurt(damage, CryoFreezing.DAMAGE * potency);
        }

        if (target.isFullyFrozen()) {
            FrozenSolid.tryFreeze(target);
        }
    }

    /** The chem thrower's cryomist. */
    private static void cryomist(
        ServerLevel level,
        LivingEntity target,
        float strength,
        @Nullable Entity source,
        int ticks,
        float potency
    ) {
        if (FrozenSolid.isFrozen(target)) {
            // No more damage; only the thaw timer goes back to full.
            FrozenSolid.keepFrozen(target);
            return;
        }

        target.clearFire();

        if (FrozenSolid.isImmune(target)) {
            return;
        }

        if (target.canFreeze()) {
            target.setTicksFrozen(
                Math.min(
                    target.getTicksRequiredToFreeze() + 20,
                    target.getTicksFrozen() + Math.round(CRYOMIST_FROST_PER_TICK * ticks * potency)
                )
            );
        }

        // Cryofluid's damage, scaled by the blast's strength; vanilla's hurt cooldown keeps it to two hits a second.
        target.hurt(damageSource(level, HumanDamageTypeKeys.CRYO_VAPOR, source), CRYOMIST_DAMAGE * strength * potency);
        FrozenSolid.tryFreeze(target);
    }

    // ------------------------------------------------------------------------------------------------------------
    // Infernium
    // ------------------------------------------------------------------------------------------------------------

    /** Lava damage as a mist: vanilla's lavaHurt, credited to the shooter. */
    private static void lava(ServerLevel level, LivingEntity target, @Nullable Entity source, float potency) {
        if (target.fireImmune() || inFullMk50(target)) {
            return;
        }

        target.igniteForSeconds(LAVA_IGNITE_SECONDS);
        target.hurt(damageSource(level, HumanDamageTypeKeys.INFERNIUM_VAPOR, source), LAVA_DAMAGE * potency);
    }

    /**
     * A full sealed MK50 set: infernium vapor neither ignites nor burns the wearer (cryo is already refused via
     * {@code cryo_protective_armor}). Only the vapor; ordinary fire and lava still burn.
     */
    private static boolean inFullMk50(LivingEntity target) {
        return com.blib.api.common.entity.v1.BLibEntityPredicates.hasFullArmorSetMatching(
            target,
            stack -> stack.is(com.human.common.registry.tag.HumanItemTags.MK50_ARMOR)
        );
    }

    // ------------------------------------------------------------------------------------------------------------
    // The acids
    // ------------------------------------------------------------------------------------------------------------

    private static boolean acidImmune(LivingEntity target) {
        return target.getType().is(ACID_IMMUNE_ENTITIES)
            || target.getItemBySlot(EquipmentSlot.FEET).is(ACID_IMMUNE_ITEMS)
            || com.human.common.util.GeneImmunity.acidImmune(target);
    }

    /** Xeno acid (and nether acid, which also ignites): AcidEffects' damage and interval. */
    private static void acid(
        ServerLevel level,
        LivingEntity target,
        @Nullable Entity source,
        int ticks,
        boolean nether,
        float potency
    ) {
        if (acidImmune(target) || !dueThisCall(target, AcidEffects.HIT_INTERVAL_TICKS, ticks)) {
            return;
        }

        if (nether) {
            target.igniteForTicks(AcidEffects.IGNITE_TICKS);
        }

        target.hurt(damageSource(level, HumanDamageTypeKeys.ACID_VAPOR, source), AcidEffects.DAMAGE * potency);
    }

    /**
     * Irradium's radiation: avp_human's Radiation effect for 10 s, topped up every half second while they stay in it -
     * the effect deals the radiation damage. Its freezing is cryo's, applied separately.
     */
    private static void irradiate(LivingEntity target, int ticks) {
        if (dueThisCall(target, AcidEffects.HIT_INTERVAL_TICKS, ticks)) {
            target.addEffect(new MobEffectInstance(HumanMobEffects.getRadiationHolder(), AcidEffects.RADIATION_TICKS));
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Whether an effect that fires every {@code interval} ticks is due in the {@code ticks} this call stands for - read
     * off the target's own tick count, as the liquids do, so two machines on one mob do not double it.
     */
    private static boolean dueThisCall(LivingEntity target, int interval, int ticks) {
        return ticks >= interval || target.tickCount % interval < ticks;
    }

    /** A damage type, credited to whoever released the vapor (so the kill and the anger are theirs). */
    private static DamageSource damageSource(ServerLevel level, ResourceKey<DamageType> type, @Nullable Entity source) {
        var holder = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type);
        return source == null ? new DamageSource(holder) : new DamageSource(holder, source);
    }

}
