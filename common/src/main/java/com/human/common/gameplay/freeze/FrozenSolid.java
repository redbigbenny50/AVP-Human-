package com.human.common.gameplay.freeze;

import com.human.Human;
import com.human.common.gameplay.fluid.CryoFreezing;
import com.human.common.network.packet.S2CFrozenSolidPayload;
import com.human.common.registry.init.HumanMobEffects;
import com.human.common.registry.tag.HumanEntityTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Freezing solid, the shared rule for avp_human, avp_alien and avp_predator. A freeze source calls {@link #tryFreeze}:
 * non-hostile mobs, or hostiles at 10% health or less, get the Frozen Solid effect for {@link #FROZEN_TICKS} ticks (AI
 * off, still hurtable; fire thaws it). Never players or cryo-immune mobs. The other mods call it by name. Frozen mobs
 * are announced to watchers once a second ({@link #tickLevel}) so clients can draw the frost.
 */
public final class FrozenSolid {

    /** Five minutes. */
    public static final int FROZEN_TICKS = 6000;

    /** Mobs at or below this share of their health can be frozen. */
    public static final float HEALTH_FRACTION = 0.10F;

    /** How often watchers are told which mobs are frozen. */
    private static final int SYNC_INTERVAL = 20;

    /** Frozen mobs on the server, for the sync. Weak: an unloaded or dead mob simply drops out. */
    private static final Set<LivingEntity> FROZEN = Collections.newSetFromMap(new WeakHashMap<>());

    private FrozenSolid() {}

    /**
     * Freezes this mob solid if the rule allows it. The entry point every freeze source calls — including the other
     * mods, by name. {@return whether it is frozen solid now}
     */
    public static boolean tryFreeze(LivingEntity target) {
        return freeze(target, false);
    }

    /**
     * As {@link #tryFreeze} without the health rule (the yautja freeze grenade): any mob that can be frozen solid is,
     * at once. Never a player or anything cold-immune, and strain rules still apply. avp_predator calls this by name.
     * {@return whether it is frozen solid now}
     */
    public static boolean forceFreeze(LivingEntity target) {
        return freeze(target, true);
    }

    private static boolean freeze(LivingEntity target, boolean anyHealth) {
        if (target.level().isClientSide || !target.isAlive()) {
            return false;
        }

        if (isFrozen(target)) {
            return true;
        }

        // Nether eggs die outright from cryo, unless the strain is immune to cold.
        if (target.getType().is(HumanEntityTypeTags.SHATTERS_FROM_COLD)) {
            if (!isImmune(target)) {
                target.kill();
            }

            return false;
        }

        // BLib's freeze rules: some mobs (yautja Hunters and Champions) are never frozen solid though cold still hurts
        // them. Kept out of isImmune, which also stops cold damage.
        var allowed = anyHealth
            ? !(target instanceof Player) && !isImmune(target) && !com.blib.api.common.capture.v1.FreezeRules.isSolidImmune(target)
            : canFreezeSolid(target);

        if (!allowed) {
            return false;
        }

        // Nether adults: a 50/50 chance to freeze or burst.
        if (target.getType().is(HumanEntityTypeTags.FREEZE_OR_EXPLODE) && target.getRandom().nextBoolean()) {
            coldBurst(target);
            return false;
        }

        target.addEffect(new MobEffectInstance(HumanMobEffects.getFrozenSolidHolder(), FROZEN_TICKS, 0, false, false, true));
        track(target);
        // Remember whether it was already caught: a yautja caught only because it is frozen breaks out if it thaws over
        // 15%; one caught before it froze stays caught.
        com.blib.api.common.capture.v1.CaptureRules.noteFrozen(target);

        // Played once, as it freezes (an already-frozen mob returned above), and not for a specimen pulled out of a
        // cryotank. A slight pitch spread so a group frozen at once doesn't sound like one stacked sample.
        target.level()
            .playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                com.human.common.registry.init.HumanSoundEvents.FREEZE_SOLID.get(),
                target.getSoundSource(),
                1.0F,
                0.9F + target.getRandom().nextFloat() * 0.2F
            );

        return true;
    }

    /**
     * A specimen pulled out of a cryotank on a lead, cord or chain comes out frozen solid with a fresh thaw timer,
     * whatever its health. Server side.
     */
    public static void freezeOutOfCryo(LivingEntity target) {
        if (target.level().isClientSide || !target.isAlive() || target instanceof Player) {
            return;
        }

        if (target.getType().is(HumanEntityTypeTags.FREEZE_SOLID_IMMUNE)) {
            return;
        }

        target.addEffect(new MobEffectInstance(HumanMobEffects.getFrozenSolidHolder(), FROZEN_TICKS, 0, false, false, true));
        track(target);
        // Not noted again here: the specimen keeps the record made when it was first frozen (or taken by the tank).
        // Noting now would count shackles put on after the freeze, and the yautja would never break out.
    }

    /** A real attack on a frozen mob can break it free of the ice; smaller damage does not. */
    public static final float BREAK_ATTACK_DAMAGE = 2.0F;

    /** A fall dealing this much (a drop of about seven blocks) breaks the ice too - always. */
    public static final float BREAK_FALL_DAMAGE = 4.0F;

    /** The chance an attack on a frozen mob breaks it free. */
    public static final float BREAK_ATTACK_CHANCE = 0.70F;

    /**
     * Called after a frozen mob takes damage (MixinLivingEntity_FrozenAttacker). An attack or explosion of at least
     * {@link #BREAK_ATTACK_DAMAGE} breaks the ice with {@link #BREAK_ATTACK_CHANCE} chance; a fall of at least
     * {@link #BREAK_FALL_DAMAGE} always does. Cold, vapor clouds and damage with no attacker never do. The mob thaws as
     * if the effect ran out. Server side.
     */
    public static void onHurt(LivingEntity target, net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (target.level().isClientSide || !target.isAlive() || !isFrozen(target) || !breaksIce(source, amount)) {
            return;
        }

        // A heavy fall always shatters it; an attack only usually does.
        if (!source.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && target.getRandom().nextFloat() >= BREAK_ATTACK_CHANCE) {
            return;
        }

        target.removeEffect(HumanMobEffects.getFrozenSolidHolder());
        target.setTicksFrozen(0);
        target.level()
            .playSound(
                null,
                target.getX(),
                target.getY(),
                target.getZ(),
                com.human.common.registry.init.HumanSoundEvents.FROZEN_BREAK.get(),
                target.getSoundSource(),
                1.0F,
                0.9F + target.getRandom().nextFloat() * 0.2F
            );
    }

    /** A held mob's thaw timer is topped back up only once it has run down by this much (5 s). */
    private static final int KEEP_FROZEN_MARGIN_TICKS = 100;

    /**
     * Keeps an already-frozen mob frozen while cold keeps reaching it (distributor fog, a chem thrower stream,
     * cryofluid). The thaw timer is reset only after it has run down {@value #KEEP_FROZEN_MARGIN_TICKS} ticks, so
     * watchers get one effect update every five seconds instead of every tick.
     */
    public static void keepFrozen(LivingEntity target) {
        var current = target.getEffect(HumanMobEffects.getFrozenSolidHolder());

        if (current != null && current.getDuration() > FROZEN_TICKS - KEEP_FROZEN_MARGIN_TICKS) {
            return;
        }

        target.addEffect(new MobEffectInstance(HumanMobEffects.getFrozenSolidHolder(), FROZEN_TICKS, 0, false, false, true));
        track(target);
    }

    /** Cold of any kind: cryofluid, cryo vapor, and anything in vanilla's is_freezing (powder snow, freeze blasts). */
    public static boolean isColdDamage(net.minecraft.world.damagesource.DamageSource source) {
        return source.is(com.human.common.registry.key.HumanDamageTypeKeys.CRYOFLUID)
            || source.is(com.human.common.registry.key.HumanDamageTypeKeys.CRYO_VAPOR)
            || source.is(net.minecraft.tags.DamageTypeTags.IS_FREEZING);
    }

    private static boolean breaksIce(net.minecraft.world.damagesource.DamageSource source, float amount) {
        if (
            isColdDamage(source)
                // Gas, not a blow: a vapor cloud is credited to whoever fired it, but standing in it is not being hit.
                || source.is(com.human.common.registry.key.HumanDamageTypeKeys.ACID_VAPOR)
                || source.is(com.human.common.registry.key.HumanDamageTypeKeys.INFERNIUM_VAPOR)
        ) {
            return false;
        }

        if (source.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) {
            return amount >= BREAK_FALL_DAMAGE;
        }

        var isAttack = source.getEntity() != null
            || source.getDirectEntity() != null
            || source.is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION);

        return isAttack && amount >= BREAK_ATTACK_DAMAGE;
    }

    /** {@return whether the rule lets this mob be frozen solid right now} */
    public static boolean canFreezeSolid(LivingEntity target) {
        if (target instanceof Player || isImmune(target) || com.blib.api.common.capture.v1.FreezeRules.isSolidImmune(target)) {
            return false;
        }

        // Eggs freeze at any health, so they don't open.
        if (target.getType().is(HumanEntityTypeTags.FREEZES_INSTANTLY)) {
            return true;
        }

        // A mob may have its own fraction through BLib's freeze rules (a yautja freezes at 15%).
        var fraction = com.blib.api.common.capture.v1.FreezeRules.healthFraction(target, HEALTH_FRACTION);

        return !isHostile(target) || target.getHealth() <= target.getMaxHealth() * fraction;
    }

    /**
     * Whether cryo touching this does its whole job at once (freeze an egg solid, or kill a nether egg) instead of
     * damaging it first. Callers check this BEFORE dealing cryo damage: avp_alien eggs open when they are hurt, so a
     * damaged egg would hatch before it froze.
     */
    public static boolean reactsOnContact(LivingEntity target) {
        var type = target.getType();

        return (type.is(HumanEntityTypeTags.FREEZES_INSTANTLY) || type.is(HumanEntityTypeTags.SHATTERS_FROM_COLD))
            && !isImmune(target);
    }

    /** A creeper's blast power, at drone size (avp_alien's drone is 0.8 x 1.98). */
    private static final float BURST_BASE_POWER = 3.0F;

    private static final float DRONE_SIZE = 0.8F * 1.98F;

    /** Even an empress's blast stops here. */
    private static final float BURST_MAX_POWER = 8.0F;

    private static final double LIMB_HORIZONTAL_VELOCITY = 0.18;

    private static final double LIMB_VERTICAL_VELOCITY = 0.14;

    /**
     * The "explode" half of the nether 50/50: no block damage, power a creeper's at drone size growing with the square
     * root of the mob's side-on area, capped at {@value #BURST_MAX_POWER}. Limbs are blown off first (as avp_alien's
     * boiler does), then it dies and drops what it would.
     */
    private static void coldBurst(LivingEntity target) {
        var level = target.level();
        var random = target.getRandom();
        var size = target.getBbWidth() * target.getBbHeight();
        var power = Math.min(BURST_MAX_POWER, BURST_BASE_POWER * (float) Math.max(1.0, Math.sqrt(size / DRONE_SIZE)));
        var centre = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);

        for (var definition : com.blib.api.common.dismemberment.v1.LimbDismemberer.getRemainingDefinitions(target)) {
            var angle = random.nextDouble() * Math.TAU;
            var horizontal = LIMB_HORIZONTAL_VELOCITY * (0.65 + random.nextDouble() * 0.7);
            var vertical = LIMB_VERTICAL_VELOCITY * (0.65 + random.nextDouble() * 0.7);
            var velocity = new net.minecraft.world.phys.Vec3(Math.cos(angle) * horizontal, vertical, Math.sin(angle) * horizontal);

            com.blib.api.common.dismemberment.v1.LimbDismemberer.detach(target, definition.id(), limb -> {
                limb.moveTo(centre, target.getYRot(), target.getXRot());
                limb.launch(velocity);
            });
        }

        level.explode(target, centre.x, centre.y, centre.z, power, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
        target.kill();
    }

    /**
     * {@return whether this mob follows the 10% rule rather than freezing at once} Every Enemy, plus marines, which are
     * not Enemy and would otherwise freeze at full health.
     */
    public static boolean isHostile(LivingEntity target) {
        return target instanceof Enemy || target instanceof com.human.common.gameplay.entity.living.human.marine.Marine;
    }

    public static boolean isImmune(LivingEntity target) {
        return target.getType().is(HumanEntityTypeTags.FREEZE_SOLID_IMMUNE)
            || CryoFreezing.isImmune(target)
            || target.isInvulnerableTo(CryoFreezing.damageSource(target));
    }

    public static boolean isFrozen(LivingEntity target) {
        return target.hasEffect(HumanMobEffects.getFrozenSolidHolder());
    }

    /**
     * {@return whether something is pulling this mob} A lead, the titanium capture cord, or avp_alien's capture chain
     * (held, or chained to another mob). A tethered frozen mob can be dragged by the pull but still can't move itself.
     */
    public static boolean isTethered(LivingEntity target) {
        return target instanceof net.minecraft.world.entity.Mob mob
            && (mob.isLeashed()
                || com.human.common.gameplay.item.CaptureCordTether.isHeld(mob)
                || com.human.compatibility.avp_alien.AlienCaptureChain.isTethered(mob));
    }

    /**
     * Saved on a mob that is on a lead while frozen but could not normally take one (any hostile). When it thaws, the
     * lead lets go — see MixinMob_FrozenSolid.
     */
    public static final String FROZEN_LEASH_TAG = "avp_human.frozen_leash";

    /** Set while {@link #vanillaCanBeLeashed} asks the lead rule, so the frozen exception stays out of the answer. */
    private static final ThreadLocal<Boolean> ASKING_VANILLA_LEASH_RULE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    /** {@return whether the lead rule is being asked without the frozen exception} See MixinMob_FrozenSolid. */
    public static boolean isAskingVanillaLeashRule() {
        return ASKING_VANILLA_LEASH_RULE.get();
    }

    /**
     * {@return whether this mob could take a lead if it were not frozen} The mixins let any frozen mob take one, so
     * asking canBeLeashed() while it is frozen always says yes; this asks the mob's own rule instead.
     */
    public static boolean vanillaCanBeLeashed(net.minecraft.world.entity.Mob mob) {
        ASKING_VANILLA_LEASH_RULE.set(Boolean.TRUE);
        try {
            return mob.canBeLeashed();
        } finally {
            ASKING_VANILLA_LEASH_RULE.set(Boolean.FALSE);
        }
    }

    /** Called by the effect each tick, so a frozen mob loaded from a save is synced too. */
    public static void track(LivingEntity target) {
        if (!target.level().isClientSide) {
            FROZEN.add(target);
        }
    }

    /** Registered on post-level-tick: tells everyone watching which mobs are frozen. */
    public static void tickLevel(Level level) {
        if (!(level instanceof ServerLevel serverLevel) || FROZEN.isEmpty() || serverLevel.getGameTime() % SYNC_INTERVAL != 0) {
            return;
        }

        FROZEN.removeIf(entity -> entity.isRemoved() || !entity.isAlive() || !isFrozen(entity));

        for (var entity : FROZEN) {
            if (entity.level() == serverLevel) {
                Human.MOD.networking().sendToAllClientsTrackingEntity(entity, new S2CFrozenSolidPayload(entity.getId()));
            }
        }
    }
}
