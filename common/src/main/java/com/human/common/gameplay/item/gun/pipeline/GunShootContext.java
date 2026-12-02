package com.human.common.gameplay.item.gun.pipeline;

import com.blib.api.common.block.v1.DynamicBlockLighting;
import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.ItemCooldownUser;
import com.human.common.gameplay.item.gun.FireModeConfig;
import com.human.common.gameplay.item.gun.GunConfig;
import com.human.common.gameplay.item.gun.GunHeat;
import com.human.common.gameplay.item.gun.attack.GunAttackConfig;
import com.human.common.gameplay.item.gun.pipeline.step.GunShootStep;
import com.human.common.gameplay.item.gun.pipeline.step.impl.CheckCooldownStep;
import com.human.common.gameplay.item.gun.pipeline.step.impl.CheckReloadingStep;
import com.human.common.gameplay.item.gun.pipeline.step.impl.CheckShootDelayStep;
import com.human.common.registry.init.HumanDataComponents;
import com.human.common.registry.init.item.HumanGunItems;
import com.just.core.functional.option.Option;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record GunShootContext(
    int currentAmmunition,
    FireModeConfig fireModeConfig,
    GunConfig gunConfig,
    GunItem gunItem,
    boolean isFirstTick,
    boolean isShooterImmortal,
    ItemStack itemStack,
    LivingEntity shooter,
    int tickProgress
) {

    public static Option<GunShootContext> create(
        LivingEntity shooter,
        ItemStack itemStack,
        int tickProgress
    ) {
        return !(itemStack.getItem() instanceof GunItem gunItem)
            ? Option.none()
            : Option.some(new GunShootContext(shooter, gunItem, itemStack, tickProgress));
    }

    // TODO: Maybe the cooldown step should come before the shoot delay step?
    private static final List<GunShootStep> STEPS = List.of(
        CheckShootDelayStep.INSTANCE,
        CheckCooldownStep.INSTANCE,
        CheckReloadingStep.INSTANCE
    );

    public GunShootContext(LivingEntity shooter, GunItem gunItem, ItemStack itemStack, int tickProgress) {
        this(
            itemStack.getOrDefault(HumanDataComponents.AMMUNITION.get(), 0),
            gunItem.getGunConfig().getDefaultFireMode(),
            gunItem.getGunConfig(),
            gunItem,
            tickProgress == 0,
            BLibEntityPredicates.isInvulnerable(shooter),
            itemStack,
            shooter,
            tickProgress
        );
    }

    public GunShootResult shoot() {
        // ⚠ NO LONGER AN OLD PAINLESS SPECIAL CASE. Any gun carrying a heat profile is locked out while overheated;
        // a gun without one has no heat state and this is a null check that always passes.
        if (gunConfig.heatProfile() != null && GunHeat.isOverheated(itemStack, shooter.level())) {
            return GunShootResult.COOLDOWN;
        }

        for (var step : STEPS) {
            var result = step.apply(this);

            if (result != GunShootResult.CONTINUE) {
                return result;
            }
        }

        var gunAttackConfig = new GunAttackConfig(gunConfig, fireModeConfig, shooter, itemStack);
        var result = fireModeConfig
            .gunAttackAction()
            .shoot(gunAttackConfig);

        runPostEffects();

        return result;
    }

    private void runPostEffects() {
        if (shooter.level().isClientSide) {
            // Post-effects only run server-side.
            return;
        }

        DynamicBlockLighting.emitTemporaryLight(shooter);

        consumeAmmunition();

        applyOldPainlessMovementPenalty();

        applyGunHeat();

        updateItemStackDamage();

        playSecondaryShootSoundEffect();

        playPrimaryShootSoundEffects();

        var itemCooldowns = ItemCooldownUser.getItemCooldownsOrNull(shooter);

        if (itemCooldowns != null) {
            itemCooldowns.addCooldown(gunItem, fireModeConfig.cooldownInTicks());
        }
    }

    private void consumeAmmunition() {
        if (!isShooterImmortal) {
            itemStack.set(
                HumanDataComponents.AMMUNITION.get(),
                Math.max(currentAmmunition - fireModeConfig.consumedAmmunitionPerShot(), 0)
            );
        }
    }

    private void updateItemStackDamage() {
        if (!isShooterImmortal) {
            itemStack.hurtAndBreak(1, shooter, EquipmentSlot.MAINHAND);
        }
    }

    private void applyOldPainlessMovementPenalty() {
        if (gunItem != HumanGunItems.OLD_PAINLESS.get()) {
            return;
        }

        // Refreshed by each live round, then clears almost immediately after the trigger is released.
        shooter.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 1, true, false, false));
    }

    private void applyGunHeat() {
        var heatProfile = gunConfig.heatProfile();

        if (heatProfile != null) {
            GunHeat.addShotHeat(shooter, itemStack, gunItem, heatProfile);
        }
    }

    private void playSecondaryShootSoundEffect() {
        var shootDelayInTicks = fireModeConfig.shootDelayInTicks();
        var secondaryShootSoundFrequencyInTicks = fireModeConfig.secondaryShootSoundFrequencyInTicks();
        var secondaryShootSoundEvent = fireModeConfig.secondaryShootSoundEvent();

        if (
            secondaryShootSoundEvent != null
                && (tickProgress == shootDelayInTicks
                    || (tickProgress + shootDelayInTicks) % secondaryShootSoundFrequencyInTicks == 0)
        ) {
            shooter.level()
                .playSound(null, shooter.blockPosition(), secondaryShootSoundEvent.get(), shooter.getSoundSource());
        }
    }

    private void playPrimaryShootSoundEffects() {
        var primaryShootSoundFrequencyInTicks = fireModeConfig.primaryShootSoundFrequencyInTicks();

        // A gun with no shot sound (the chem thrower, whose spray sound runs on each client as start / loop / stop).
        if (fireModeConfig.primaryShootSoundEvent() == null) {
            return;
        }

        if (primaryShootSoundFrequencyInTicks <= 0 || tickProgress % primaryShootSoundFrequencyInTicks == 0) {
            shooter.level()
                .playSound(null, shooter.blockPosition(), fireModeConfig.primaryShootSoundEvent().get(), shooter.getSoundSource());
        }
    }

}
