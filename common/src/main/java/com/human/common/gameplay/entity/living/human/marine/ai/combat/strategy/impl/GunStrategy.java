package com.human.common.gameplay.entity.living.human.marine.ai.combat.strategy.impl;

import com.blib.api.common.goap.v1.GOAPSensors;
import com.blib.api.common.inventory.v1.BLibInventory;
import com.blib.api.common.inventory.v1.BLibInventoryHolder;
import com.human.common.gameplay.entity.living.human.ai.AttributeUtil;
import com.human.common.gameplay.entity.living.human.marine.ai.combat.CombatSensors;
import com.human.common.gameplay.entity.living.human.marine.ai.combat.strategy.WeaponStrategy;
import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.gun.FireModeConfig;
import com.human.common.gameplay.item.gun.animation.GunAnimationEvents;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.tag.HumanItemTags;
import com.just.ai.goap.StateKey;
import com.just.ai.goap.action.Action;
import com.just.ai.goap.state.Blackboard;
import com.just.ai.goap.state.ReadableWorldState;
import com.just.core.functional.option.Option;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

public class GunStrategy implements WeaponStrategy {

    private static final StateKey<Integer> TICK_COUNTDOWN = StateKey.sensed("tick_countdown");

    /** Tick at which this marine may next pull the trigger. */
    private static final StateKey<Integer> NEXT_SHOT_TICK = StateKey.sensed("next_shot_tick");

    /** Rounds left in the current burst, for weapons fast enough to need bursting. */
    private static final StateKey<Integer> BURST_REMAINING = StateKey.sensed("burst_remaining");

    /** Gap between bursts. Burst LENGTH is per-weapon; see {@code FireModeConfig.burstRounds}. */
    private static final int BURST_PAUSE_IN_TICKS = 30;

    /** The crowd-control score against a single enemy: the middle, so spread neither helps nor hurts. */
    private static final double NEUTRAL_CROWD_CONTROL_SCORE = 0.5;

    /**
     * Projectiles per second at which the crowd-control term reaches half strength; near a rifle's rate, so rifles and
     * miniguns separate.
     */
    private static final double CROWD_CONTROL_HALF_POINT = 10.0;

    /**
     * Inside this distance a spin-up weapon becomes the wrong tool: something closing in arrives before the barrels are
     * up to speed.
     */
    private static final double CLOSE_QUARTERS_DISTANCE_IN_BLOCKS = 8.0;

    /**
     * Spin-up at which the close-quarters handicap is at full strength. Derived from the weapon's spin-up rather than
     * naming Old Painless, so other spin-up weapons inherit it.
     */
    private static final double FULL_SPIN_UP_IN_TICKS = 20.0;

    /**
     * How much of the range score a full spin-up loses at point-blank. Tuned against the issued-weapon bonus: higher
     * ranked a minigun below the pistol up close.
     */
    private static final double MAXIMUM_CLOSE_QUARTERS_PENALTY = 0.45;

    /** Tick at which an in-progress reload completes, or {@link #NOT_RELOADING} when idle. */
    private static final StateKey<Integer> RELOAD_FINISH_TICK = StateKey.sensed("reload_finish_tick");

    /** Blackboard has set/get but no remove, so idleness needs a value rather than an absence. */
    private static final int NOT_RELOADING = Integer.MIN_VALUE;

    /**
     * A marine swaps magazines below this fraction, like players. Not zero: an empty gun stops being a valid weapon,
     * GOAP hands the marine something else, and the reload never happens.
     */
    private static final float RELOAD_THRESHOLD = 0.10F;

    @Override
    public boolean isValidItemStack(ItemStack itemStack) {
        if (!itemStack.is(HumanItemTags.GUNS)) {
            return false;
        }

        return itemStack.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0) > 0;
    }

    @Override
    public boolean isValidWorldState(LivingEntity livingEntity, ReadableWorldState worldState) {
        return true;
    }

    @Override
    public ScoreResult computeScore(LivingEntity livingEntity, ReadableWorldState worldState, ItemStack itemStack) {
        if (!(livingEntity instanceof Mob mob)) {
            return ScoreResult.zero();
        }

        var target = mob.getTarget();

        if (target == null) {
            return ScoreResult.zero();
        }

        // A rocket that would land danger-close scores nothing, so the marine switches guns.
        if (isRocketLauncher(itemStack) && isDangerClose(mob, target)) {
            return ScoreResult.zero();
        }

        var effectivenessScore = computeEffectivenessScore(mob, target, worldState, itemStack);
        var rangeScore = computeRangeScore(mob, target, worldState, itemStack);
        var riskScore = computeRiskScore(mob, target, worldState, itemStack);
        var crowdControlScore = computeCrowdControlScore(worldState, itemStack);
        var familiarityScore = computeFamiliarityScore(itemStack);

        return ScoreResult.of(
            Weights.DEFAULT,
            effectivenessScore,
            rangeScore,
            riskScore,
            crowdControlScore,
            familiarityScore
        );
    }

    @Override
    public double getRangeForWeapon(LivingEntity livingEntity, ItemStack itemStack) {
        if (itemStack.getItem() instanceof GunItem gunItem) {
            return gunItem.getGunConfig().getDefaultFireMode().range();
        }

        var attributes = livingEntity.getAttributes();
        var attribute = Attributes.ENTITY_INTERACTION_RANGE;

        return attributes.hasAttribute(attribute)
            ? attributes.getBaseValue(attribute)
            : attribute.value().getDefaultValue();
    }

    @Override
    public Action.Signal execute(Action.Context<? extends LivingEntity> context) {
        var livingEntity = context.getActor();
        var worldState = context.getWorldState();
        var blackboard = context.getBlackboard(Blackboard.Scope.ACTION);

        if (!(livingEntity instanceof Mob mob)) {
            return Action.Signal.ABORT;
        }

        var target = mob.getTarget();

        if (target == null) {
            return Action.Signal.ABORT;
        }

        var currentTickCountdown = blackboard.getOrNull(TICK_COUNTDOWN);

        if (currentTickCountdown == null) {
            currentTickCountdown = Integer.MAX_VALUE;
            blackboard.set(TICK_COUNTDOWN, currentTickCountdown);
        } else {
            currentTickCountdown -= 1;
            blackboard.set(TICK_COUNTDOWN, currentTickCountdown);
        }

        var tickCountdown = currentTickCountdown;
        var equippedWeaponOption = worldState.getOrDefault(CombatSensors.BEST_WEAPON_IN_HANDS.key(), Option.none());

        equippedWeaponOption.ifSome(equippedWeapon -> {
            var equipmentSlot = equippedWeapon.itemTarget().equipmentSlot();
            var itemStack = mob.getItemBySlot(equipmentSlot);

            if (itemStack.getItem() instanceof GunItem gunItem) {
                // Always look at the target while shooting.
                mob.lookAt(EntityAnchorArgument.Anchor.EYES, target.getEyePosition());
                mob.getLookControl().setLookAt(target);
                squareBodyToAim(mob);

                if (tickReload(mob, blackboard, gunItem, itemStack)) {
                    // Committed to the magazine change: not interruptible, and not protected either.
                    return;
                }

                // Never a rocket danger-close: its blast spares only marines. Checked here as well as in scoring, for
                // the ticks
                // before the weapon choice catches up.
                if (isRocketLauncher(itemStack) && isDangerClose(mob, target)) {
                    return;
                }

                // Cheap trigger and sight tests first (sight is cached per tick); the costly line-of-fire scan only
                // runs when
                // actually firing.
                if (!canPullTrigger(mob, blackboard) || !mob.getSensing().hasLineOfSight(target)) {
                    return;
                }

                // Check the line of fire: a friendly in the line means hold fire and step sideways to clear it.
                var perfLap = com.blib.api.common.perf.v1.BLibPerf.start();
                var clear = hasClearLineOfFire(mob, target);
                perfLap = com.blib.api.common.perf.v1.BLibPerf.lap(mob, "marine.gun.lineOfFire", perfLap);

                if (!clear) {
                    sidestep(mob);
                    return;
                }

                // No shots into walls: firing needs clear line of sight to the target (checked above).
                {
                    gunItem.onUseTick(mob.level(), mob, itemStack, tickCountdown);
                    com.blib.api.common.perf.v1.BLibPerf.lap(mob, "marine.gun.fire", perfLap);

                    // Squad tactics: an anchor's shot pulls the big threat back onto it (MarineSquads).
                    if (mob instanceof com.human.common.gameplay.entity.living.human.marine.Marine marine) {
                        com.human.common.gameplay.entity.living.human.marine.squad.MarineSquads.onShot(marine, target);
                    }

                    scheduleNextShot(mob, blackboard, gunItem);
                }
            }
        });

        return Action.Signal.CONTINUE;
    }

    /** How close a rocket may land to the marine or to anything friendly, in blocks. */
    public static final double DANGER_CLOSE_IN_BLOCKS = 6.0;

    private static boolean isRocketLauncher(ItemStack itemStack) {
        return itemStack.getItem() instanceof GunItem gunItem
            && gunItem.getGunConfig()
                .getDefaultFireMode()
                .gunAttackAction() == com.human.common.gameplay.item.gun.attack.projectile.RocketProjectileGunAttackAction.INSTANCE;
    }

    /** The target is within the blast radius of the marine itself, or of anything friendly. */
    private static boolean isDangerClose(Mob mob, LivingEntity target) {
        if (mob.distanceToSqr(target) < DANGER_CLOSE_IN_BLOCKS * DANGER_CLOSE_IN_BLOCKS) {
            return true;
        }

        return !mob.level()
            .getEntitiesOfClass(
                LivingEntity.class,
                target.getBoundingBox().inflate(DANGER_CLOSE_IN_BLOCKS),
                other -> other != mob && other != target && other.isAlive() && isFriendly(mob, other)
            )
            .isEmpty();
    }

    /** Nothing friendly between the muzzle and the target. */
    private static boolean hasClearLineOfFire(Mob mob, LivingEntity target) {
        var from = mob.getEyePosition();
        var to = target.getBoundingBox().getCenter();
        var corridor = new net.minecraft.world.phys.AABB(from, to).inflate(1.0);

        for (var other : mob.level().getEntitiesOfClass(LivingEntity.class, corridor, LivingEntity::isAlive)) {
            if (other == mob || other == target || !isFriendly(mob, other)) {
                continue;
            }

            if (other.getBoundingBox().inflate(0.3).clip(from, to).isPresent()) {
                return false;
            }
        }

        return true;
    }

    /**
     * Who a marine must not shoot through or blow up: any player that is not its target, every human, villagers and
     * iron golems, and anyone's tamed animal.
     *
     * @param mob   the marine
     * @param other the entity in question
     * @return true when the marine must not shoot through or blow up {@code other}
     */
    public static boolean isFriendly(Mob mob, LivingEntity other) {
        // A soldier of a faction at war with this one is fair game, grenades included (SoldierFactions).
        if (com.human.common.gameplay.entity.living.human.soldier.SoldierFactions.atWar(mob, other)) {
            return false;
        }

        if (other instanceof net.minecraft.world.entity.player.Player player) {
            return !player.isSpectator();
        }

        return other instanceof com.human.common.gameplay.entity.living.human.AbstractHuman
            || other instanceof net.minecraft.world.entity.npc.AbstractVillager
            || other instanceof net.minecraft.world.entity.animal.IronGolem
            || (other instanceof net.minecraft.world.entity.OwnableEntity ownable && ownable.getOwnerUUID() != null)
            || com.human.common.gameplay.entity.living.human.marine.MarineAllyUtil.isMarineAlly(mob, other)
            // The alien truce: a yautja fighting the same xenos is not shot through, or grenaded.
            || (mob instanceof com.human.common.gameplay.entity.living.human.marine.Marine marine
                && com.human.common.gameplay.entity.living.human.marine.MarineAlienTruce.spares(marine, other));
    }

    /** A step to one side to clear a blocked shot; the side alternates each second so it never walks off for good. */
    private static void sidestep(Mob mob) {
        if (
            mob.onGround()
                && mob.getMoveControl() instanceof com.human.common.gameplay.entity.living.human.marine.MarineMoveControl moveControl
        ) {
            var side = ((mob.tickCount / 20 + mob.getId()) & 1) == 0 ? 1.0F : -1.0F;
            moveControl.strafe(0.0F, side, 1.0D);
        }
    }

    private double computeEffectivenessScore(Mob mob, LivingEntity target, ReadableWorldState worldState, ItemStack itemStack) {
        if (itemStack.getItem() instanceof GunItem gunItem) {
            var fireMode = gunItem.getGunConfig().getDefaultFireMode();
            // Pellets count: a shotgun shell is several projectiles.
            var attackDamage = fireMode.damage() * Math.max(1, fireMode.pelletCount());
            var attackSpeed = 20.0 / Math.max(fireMode.cooldownInTicks(), 0.001);
            var damagePerSecond = attackDamage * attackSpeed;
            var targetHealth = target.getHealth();
            var timeToKillInSeconds = targetHealth / Math.max(damagePerSecond, 0.001);

            // TODO: This is a very rough approximation and doesn't account for the target's held weapons.
            var incomingDamagePerSecond = AttributeUtil.getAttributeBaseOrDefaultValue(target, Attributes.ATTACK_DAMAGE)
                * AttributeUtil.getAttributeBaseOrDefaultValue(target, Attributes.ATTACK_SPEED);
            var timeToFailureInSeconds = mob.getHealth() / Math.max(incomingDamagePerSecond, 0.001);
            // Ratio below 1: the target kills us first; above 1: we kill it first.
            var ratio = timeToFailureInSeconds / Math.max(timeToKillInSeconds, 0.001);
            // Squashed into 0..1.
            var effectiveness = ratio / (ratio + 1.0);

            return Math.clamp(effectiveness, 0.0, 1.0);
        }

        return 0;
    }

    /**
     * How well this weapon suits the fight's distance, using the weapon's own damage falloff (the numbers
     * {@code HitScanGunAttackAction} applies), so a shotgun scores high in a corridor and low across a clearing.
     */
    private double computeRangeScore(Mob mob, LivingEntity target, ReadableWorldState worldState, ItemStack itemStack) {
        var reach = getRangeForWeapon(mob, itemStack);
        var distance = mob.distanceTo(target);

        if (distance > reach) {
            // Out of range entirely. Falls away sharply rather than to zero, so an out-of-reach gun is still preferred
            // over no gun and the marine closes distance with it rather than standing empty-handed.
            return Math.exp(-(distance - reach) * 2.5) * 0.1;
        }

        if (!(itemStack.getItem() instanceof GunItem gunItem)) {
            return 1.0;
        }

        var fireMode = gunItem.getGunConfig().getDefaultFireMode();
        var falloffStart = reach * fireMode.damageFalloffStartFraction();
        var falloffSpan = Math.max(0.001, reach - falloffStart);
        var progress = Math.clamp((distance - falloffStart) / falloffSpan, 0.0, 1.0);
        var falloffScore = 1.0 - ((1.0 - fireMode.minimumDamageMultiplier()) * progress);

        return falloffScore * (1.0 - closeQuartersPenalty(fireMode, distance));
    }

    /**
     * The close-quarters handicap of a weapon that must spin up, read from {@code shootDelayInTicks}. Nothing at
     * {@link #CLOSE_QUARTERS_DISTANCE_IN_BLOCKS} blocks, full strength at point-blank.
     */
    private double closeQuartersPenalty(FireModeConfig fireMode, double distance) {
        var spinUpFraction = Math.clamp(fireMode.shootDelayInTicks() / FULL_SPIN_UP_IN_TICKS, 0.0, 1.0);

        if (spinUpFraction <= 0.0 || distance >= CLOSE_QUARTERS_DISTANCE_IN_BLOCKS) {
            return 0.0;
        }

        var closeness = Math.clamp(
            (CLOSE_QUARTERS_DISTANCE_IN_BLOCKS - distance) / CLOSE_QUARTERS_DISTANCE_IN_BLOCKS,
            0.0,
            1.0
        );

        return closeness * spinUpFraction * MAXIMUM_CLOSE_QUARTERS_PENALTY;
    }

    /**
     * How well this weapon handles several enemies: projectiles per second. Neutral against a lone target, growing as
     * more enemies arrive, so it never drags a marine off a precise weapon in a duel.
     */
    private double computeCrowdControlScore(ReadableWorldState worldState, ItemStack itemStack) {
        if (!(itemStack.getItem() instanceof GunItem gunItem)) {
            return NEUTRAL_CROWD_CONTROL_SCORE;
        }

        var targetCount = worldState.getOrDefault(GOAPSensors.NEAREST_ATTACKABLE_TARGETS.key(), List.<LivingEntity>of())
            .size();

        if (targetCount <= 1) {
            return NEUTRAL_CROWD_CONTROL_SCORE;
        }

        var fireMode = gunItem.getGunConfig().getDefaultFireMode();
        var projectilesPerSecond = Math.max(1, fireMode.pelletCount())
            * (20.0 / Math.max(fireMode.cooldownInTicks(), 0.001));
        // Saturating, so the difference between a rifle and a minigun matters far more than between two miniguns.
        var suitability = projectilesPerSecond / (projectilesPerSecond + CROWD_CONTROL_HALF_POINT);
        // Blended in by crowd size, reaching full strength at four enemies.
        var crowdWeight = Math.clamp((targetCount - 1) / 3.0, 0.0, 1.0);

        return NEUTRAL_CROWD_CONTROL_SCORE + (suitability - NEUTRAL_CROWD_CONTROL_SCORE) * crowdWeight;
    }

    /**
     * A small bonus for the weapon the marine was issued (it carries spare magazines only for that). It settles close
     * calls; a better gun from a player still wins on the other axes.
     */
    private double computeFamiliarityScore(ItemStack itemStack) {
        return itemStack.getOrDefault(HumanDataComponents.MARINE_OWNED.get(), false) ? 1.0 : 0.0;
    }

    private double computeRiskScore(Mob mob, LivingEntity target, ReadableWorldState worldState, ItemStack itemStack) {
        var targetAttackDamage = AttributeUtil.getAttributeBaseOrDefaultValue(target, Attributes.ATTACK_DAMAGE);
        return Math.clamp(targetAttackDamage / mob.getHealth(), 0, 1);
    }

    /**
     * Whether this marine may fire this tick. Paced by its own clock rather than trusting the weapon's
     * {@code ItemCooldowns}, which did not hold for marines; both are minimum intervals, so they never fight.
     */
    private static boolean canPullTrigger(Mob mob, Blackboard blackboard) {
        var nextShotTick = blackboard.getOrNull(NEXT_SHOT_TICK);

        return nextShotTick == null || mob.tickCount >= nextShotTick;
    }

    /**
     * Books the next trigger pull one weapon cooldown later, or after a pause if that round finished a burst. Burst
     * length comes from the weapon; weapons that declare none keep firing.
     */
    private static void scheduleNextShot(Mob mob, Blackboard blackboard, GunItem gunItem) {
        var fireMode = gunItem.getGunConfig().getDefaultFireMode();
        var cooldownInTicks = Math.max(1, fireMode.cooldownInTicks());
        var burstRounds = fireMode.burstRounds();

        // burstRounds 1 means no bursting: a flamethrower keeps going, a pump shotgun is paced by its own cooldown.
        if (burstRounds <= 1) {
            blackboard.set(NEXT_SHOT_TICK, mob.tickCount + cooldownInTicks);

            return;
        }

        var burstRemaining = blackboard.getOrNull(BURST_REMAINING);

        if (burstRemaining == null) {
            burstRemaining = burstRounds;
        }

        burstRemaining -= 1;

        if (burstRemaining <= 0) {
            blackboard.set(BURST_REMAINING, burstRounds);
            blackboard.set(NEXT_SHOT_TICK, mob.tickCount + BURST_PAUSE_IN_TICKS);

            return;
        }

        blackboard.set(BURST_REMAINING, burstRemaining);
        blackboard.set(NEXT_SHOT_TICK, mob.tickCount + cooldownInTicks);
    }

    /**
     * Runs the reload state machine. Returns true while the marine is swapping magazines and must not fire. Once begun
     * it runs to completion.
     */
    private static boolean tickReload(Mob mob, Blackboard blackboard, GunItem gunItem, ItemStack itemStack) {
        var reloadFinishTick = blackboard.getOrDefault(RELOAD_FINISH_TICK, NOT_RELOADING);

        if (reloadFinishTick != NOT_RELOADING) {
            if (mob.tickCount < reloadFinishTick) {
                return true;
            }

            finishReload(mob, gunItem, itemStack);
            blackboard.set(RELOAD_FINISH_TICK, NOT_RELOADING);

            return false;
        }

        if (!(mob instanceof BLibInventoryHolder inventoryHolder)) {
            return false;
        }

        var gunConfig = gunItem.getGunConfig();
        var ammunitionItemSupplier = gunConfig.ammunitionItemSupplier();

        if (ammunitionItemSupplier == null) {
            return false;
        }

        var currentAmmunition = itemStack.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0);

        // Or on the last round: for a small magazine 10% is under one round. Never on a full gun, or a one-round weapon
        // would reload after every shot.
        var maximumAmmunition = gunConfig.maximumAmmunition();

        if (
            currentAmmunition >= maximumAmmunition
                || (currentAmmunition >= maximumAmmunition * RELOAD_THRESHOLD && currentAmmunition > 1)
        ) {
            return false;
        }

        if (!inventoryHolder.getInventory().hasItem(ammunitionItemSupplier.get().asItem())) {
            return false;
        }

        blackboard.set(RELOAD_FINISH_TICK, mob.tickCount + Math.max(1, gunConfig.reloadTimeInTicks()));

        // Squad tactics, "cover me": the squad shoots whatever is on this marine while it reloads.
        if (mob instanceof com.human.common.gameplay.entity.living.human.marine.Marine marine) {
            com.human.common.gameplay.entity.living.human.marine.squad.MarineSquads.requestCover(marine);
        }
        // Open the next magazine with a fresh burst rather than resuming mid-string.
        blackboard.set(BURST_REMAINING, gunConfig.getDefaultFireMode().burstRounds());

        GunAnimationEvents.trigger(itemStack, GunAnimationEvents.RELOAD);
        playReloadSound(mob, gunConfig.getDefaultFireMode().reloadStartSoundEvent());

        return true;
    }

    /**
     * Loads {@code itemStack} from the mob's pack, exactly as the end of an in-use reload does: as many ammunition
     * items as the gun can take, a partial load when that is all there is, and the reload-finish sound. Used by
     * MarineResupply for guns that ran empty and were put away.
     *
     * @param mob       the mob carrying the gun and the ammunition
     * @param gunItem   the gun's item
     * @param itemStack the gun stack to load
     */
    public static void reloadFromPack(Mob mob, GunItem gunItem, ItemStack itemStack) {
        finishReload(mob, gunItem, itemStack);
    }

    private static void finishReload(Mob mob, GunItem gunItem, ItemStack itemStack) {
        if (!(mob instanceof BLibInventoryHolder inventoryHolder)) {
            return;
        }

        var gunConfig = gunItem.getGunConfig();
        var ammunitionItemSupplier = gunConfig.ammunitionItemSupplier();

        if (ammunitionItemSupplier == null || !inventoryHolder.getInventory().hasItem(ammunitionItemSupplier.get().asItem())) {
            return;
        }

        var currentAmmunition = itemStack.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0);
        var missingAmmunition = gunConfig.maximumAmmunition() - currentAmmunition;

        if (missingAmmunition <= 0) {
            return;
        }

        // Take as many items as needed: reloadAmount is rounds per item and defaults to 1, so taking one item gave
        // round-fed guns one bullet per reload. Mirrors GunReloading.
        var reloadAmount = Math.max(1, gunConfig.reloadAmount());
        var neededItems = (int) Math.ceil(missingAmmunition / (float) reloadAmount);
        var removeResult = inventoryHolder.getInventory().removeItem(ammunitionItemSupplier.get().asItem(), neededItems);

        // A partial take is a real outcome, not a failure - a marine down to its last two shells loads two and fights
        // on. Its count is what was actually removed.
        var consumedItems = neededItems;

        if (removeResult instanceof BLibInventory.RemoveResult.Partial partial) {
            consumedItems = partial.count();
        } else if (removeResult instanceof BLibInventory.RemoveResult.InventoryEmpty) {
            consumedItems = 0;
        }

        if (consumedItems <= 0) {
            return;
        }

        // Carries the leftover rounds over, exactly as a player's reload does.
        itemStack.set(HumanDataComponents.AMMUNITION.get(), currentAmmunition + consumedItems * reloadAmount);

        playReloadSound(mob, gunConfig.getDefaultFireMode().reloadFinishSoundEvent());
    }

    /**
     * Turns the marine's body to face its target. The arms follow {@code yBodyRot}, which for a standing mob only comes
     * within 75 degrees of the head ({@code BodyRotationControl}), so the gun pointed off-aim. {@code yBodyRotO} is
     * left alone so the renderer still interpolates.
     */
    private static void squareBodyToAim(Mob mob) {
        mob.yBodyRot = mob.getYRot();
    }

    private static void playReloadSound(Mob mob, @Nullable Supplier<SoundEvent> soundEventSupplier) {
        if (soundEventSupplier == null) {
            return;
        }

        mob.level().playSound(null, mob.blockPosition(), soundEventSupplier.get(), SoundSource.HOSTILE);
    }
}
