package com.human.common.gameplay.fluid;

import com.human.common.registry.key.HumanDamageTypeKeys;
import com.human.common.registry.tag.HumanEntityTypeTags;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/**
 * Cryofluid freezes anything in it unless it wears a full set from the {@code cryo_protective_armor} tag (the MK50,
 * plus Ad Astra's {@code freeze_resistant_armor}); leather does not help. It drives vanilla's freeze meter at a net +2
 * a tick (twice powder snow), then deals {@value #DAMAGE} every {@value #DAMAGE_INTERVAL_TICKS} ticks. Immune: the
 * {@code cryofluid_immune} tag, and anything invulnerable to the cryofluid damage type (how alien strain rules apply).
 */
public final class CryoFreezing {

    /** Added to the freeze meter each tick in the fluid. Vanilla takes 2 back off, so the net is +2. */
    public static final int FREEZE_PER_TICK = 4;

    public static final int DAMAGE_INTERVAL_TICKS = 20;

    public static final float DAMAGE = 2.0F;

    private static final EquipmentSlot[] ARMOR_SLOTS = {
        EquipmentSlot.HEAD,
        EquipmentSlot.CHEST,
        EquipmentSlot.LEGS,
        EquipmentSlot.FEET
    };

    private CryoFreezing() {}

    /** Server side only. Called by the liquid block for every living entity inside it, every tick. */
    public static void tick(LivingEntity living) {
        if (living.level().isClientSide || living.isSpectator() || living.isDeadOrDying()) {
            return;
        }

        if (isImmune(living)) {
            return;
        }

        var source = damageSource(living);

        if (living.isInvulnerableTo(source)) {
            return;
        }

        // Eggs freeze (nether ones die) the moment cryo touches them, and take no damage: a hurt egg opens.
        if (com.human.common.gameplay.freeze.FrozenSolid.reactsOnContact(living)) {
            com.human.common.gameplay.freeze.FrozenSolid.tryFreeze(living);
            return;
        }

        // Already frozen solid: cryofluid keeps it frozen (thaw timer back to full) and does no more damage.
        if (com.human.common.gameplay.freeze.FrozenSolid.isFrozen(living)) {
            com.human.common.gameplay.freeze.FrozenSolid.keepFrozen(living);
            return;
        }

        var required = living.getTicksRequiredToFreeze();
        living.setTicksFrozen(Math.min(required + FREEZE_PER_TICK, living.getTicksFrozen() + FREEZE_PER_TICK));

        if (living.isFullyFrozen() && living.tickCount % DAMAGE_INTERVAL_TICKS == 0) {
            living.hurt(source, DAMAGE);
        }

        // The shared rule: at 10% health, or any non-hostile mob, it freezes solid.
        if (living.isFullyFrozen()) {
            com.human.common.gameplay.freeze.FrozenSolid.tryFreeze(living);
        }
    }

    /** A full set of cryo-protective armour, or a mob that is immune by type. */
    public static boolean isImmune(LivingEntity living) {
        // A 100% cold resistance gene is cold immunity.
        if (living.getType().is(HumanEntityTypeTags.CRYOFLUID_IMMUNE) || com.human.common.util.GeneImmunity.coldImmune(living)) {
            return true;
        }

        for (var slot : ARMOR_SLOTS) {
            if (!living.getItemBySlot(slot).is(HumanItemTags.CRYO_PROTECTIVE_ARMOR)) {
                return false;
            }
        }

        return true;
    }

    public static DamageSource damageSource(LivingEntity living) {
        var registry = living.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);

        return new DamageSource(registry.getHolderOrThrow(HumanDamageTypeKeys.CRYOFLUID));
    }
}
