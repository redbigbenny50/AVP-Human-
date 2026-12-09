package com.human.common.gameplay.item.gun;

import com.human.common.gameplay.item.gun.animation.dispatcher.impl.M42A3SniperRifleAnimationDispatcher;
import com.human.common.gameplay.item.gun.animation.dispatcher.impl.OldPainlessAnimationDispatcher;
import com.human.common.gameplay.item.gun.attack.projectile.FlamethrowProjectileGunAttackAction;
import com.human.common.gameplay.item.gun.attack.projectile.RocketProjectileGunAttackAction;
import com.human.common.gameplay.item.gun.targeting.GunTargetingProfile;
import com.human.common.registry.init.HumanSoundEvents;
import com.human.common.registry.init.item.HumanItems;

import java.util.Objects;

public class GunData {

    public static final GunConfig F903WE_RIFLE = GunConfig.builder()
        .withDurability(2048)
        .withMaximumAmmunition(32)
        .withReloadTimeInTicks(20 * 3)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.SMALL_BULLET).get())
        .withFireMode(
            FireModeConfig.builder()
                // Service rifle - short controlled bursts.
                .withBurstRounds(5)
                .withCooldownInTicks(2)
                // One flash per round, not one long flash: see the battle rifle below.
                .withMuzzleFlashDurationInTicks(2)
                .withMuzzleFlashStrobeIntervalInTicks(1)
                .withDamage(2F * 2)
                .withRange(64)
                .withRecoil(2.5F)
                .withRecoilProfile(
                    new RecoilProfile(0.90F, 0.55F, 0.10F, 1.35F, 0.16F, 0.55F, new float[] { 0.0F, 0.65F, -0.45F, 0.35F, -0.25F })
                )
                .build()
        )
        .build();

    public static final GunConfig FLAMETHROWER_SEVASTOPOL = GunConfig.builder()
        .withDurability(4096)
        .withMaximumAmmunition(1000)
        .withReloadAmount(1000)
        .withReloadTimeInTicks(20 * 5)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.FUEL_TANK.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(1)
                .withDamage(1F)
                .withPrimaryShootSoundFrequencyInTicks(7)
                .withRange(16)
                .withReloadFinishSound(HumanSoundEvents.WEAPON_FLAMETHROWER_SEVASTOPOL_RELOAD_FINISH)
                .withReloadStartSound(HumanSoundEvents.WEAPON_FLAMETHROWER_SEVASTOPOL_RELOAD_START)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_FLAMETHROWER_SEVASTOPOL_SHOOT)
                .withGunAttackAction(FlamethrowProjectileGunAttackAction.INSTANCE)
                .build()
        )
        .build();

    /**
     * The chem thrower: runs on five vapor tanks of 1,000 each, used up whole. No ammunition item, so its reload is its
     * own ({@link com.human.common.gameplay.item.gun.chem.ChemThrowerReloading}) and shared ammo lookups skip it.
     * Damage is 0; the blast applies the vapor's effect ({@link com.human.common.gameplay.vapor.VaporEffects}).
     */
    public static final GunConfig CHEM_THROWER = GunConfig.builder()
        .withDurability(4096)
        .withMaximumAmmunition(1000)
        .withReloadAmount(1000)
        .withReloadTimeInTicks(com.human.common.gameplay.item.gun.chem.ChemThrowerReloading.RELOAD_TICKS)
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(1)
                .withDamage(0F)
                // A directed blast about 8 blocks ahead.
                .withRange(8)
                .withReloadFinishSound(HumanSoundEvents.WEAPON_FLAMETHROWER_SEVASTOPOL_RELOAD_FINISH)
                .withReloadStartSound(HumanSoundEvents.WEAPON_FLAMETHROWER_SEVASTOPOL_RELOAD_START)
                // No per-shot sound: the spray is one sound that fades in, loops while held and fades out (client
                // ChemThrowerSound, driven by the blast packets).
                .withPrimaryShootSound(null)
                .withGunAttackAction(com.human.common.gameplay.item.gun.attack.projectile.ChemBlastGunAttackAction.INSTANCE)
                .build()
        )
        .build();

    public static final GunConfig M37_12_SHOTGUN = GunConfig.builder()
        .withDurability(1024)
        .withMaximumAmmunition(6)
        .withReloadTimeInTicks(20 * 4)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.SHOTGUN_SHELL.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(20)
                .withDamage(8F * 2)
                .withKnockback(0.75F)
                .withRange(20)
                .withRecoil(8F)
                .withRecoilProfile(new RecoilProfile(3.20F, 1.20F, 0.55F, 4.50F, 0.20F, 0.72F, new float[] { -0.5F, 0.5F }))
                .withPelletCount(8)
                .withPelletSpreadDegrees(12.0F)
                .withDamageFalloff(0.30F, 0.15F)
                .withTracerFrequency(1)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_M37_12_SHOTGUN_SHOOT)
                .build()
        )
        .build();

    public static final GunConfig M41A_PULSE_RIFLE = GunConfig.builder()
        .withDurability(2048 + 1024)
        .withMaximumAmmunition(99)
        .withReloadTimeInTicks(20 * 3)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.CASELESS_BULLET.get()))
        // Burst
        .withFireMode(
            FireModeConfig.builder()
                .withConsumedAmmunitionPerShot(4)
                .withCooldownInTicks(10)
                .withDamage(6F)
                .withRange(64)
                .withRecoil(2.25F)
                .withRecoilProfile(
                    new RecoilProfile(1.10F, 0.45F, 0.14F, 1.60F, 0.13F, 0.45F, new float[] { -0.15F, 0.45F, -0.50F, 0.25F })
                )
                // Marines pull the trigger 3 times per burst before pausing (each pull fires the 4 rounds above).
                .withBurstRounds(3)
                // Four flashes per trigger pull, one per round consumed; the ballistics are still one shot. An 8-tick
                // window strobed every tick holds exactly four lit ticks and fits inside the 10-tick cooldown, so
                // changing any of these three numbers changes the flash count.
                .withMuzzleFlashDurationInTicks(8)
                .withMuzzleFlashStrobeIntervalInTicks(1)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_M41A_PULSE_RIFLE_SHOOT)
                .build()
        )
        .build();

    public static final GunConfig M42A3_SNIPER_RIFLE = GunConfig.builder()
        .withAnimationDispatcher(M42A3SniperRifleAnimationDispatcher.INSTANCE)
        .withDurability(1024)
        .withMaximumAmmunition(6)
        .withReloadTimeInTicks(20 * 7 + 10)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.HEAVY_BULLET.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(30)
                .withDamage(15F * 2)
                .withRange(128)
                .withRecoil(2.25F)
                .withRecoilProfile(new RecoilProfile(2.20F, 0.25F, 0.025F, 0.30F, 0.06F, 0.30F, new float[] { 0.0F }))
                .withTracerFrequency(1)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_M42A3_SNIPER_RIFLE_SHOOT)
                .build()
        )
        .build();

    public static final GunConfig M4RA_BATTLE_RIFLE = GunConfig.builder()
        .withDurability(2048)
        .withMaximumAmmunition(90)
        .withReloadTimeInTicks(20 * 4)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.MEDIUM_BULLET.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(2)
                .withDamage(2F * 2)
                .withRange(64)
                .withRecoil(1.25F)
                .withRecoilProfile(
                    new RecoilProfile(0.72F, 0.42F, 0.09F, 1.15F, 0.18F, 0.55F, new float[] { 0.35F, -0.35F, 0.50F, -0.20F })
                )
                // Battle rifle - short controlled bursts.
                .withBurstRounds(5)
                // A round every 2 ticks against a longer flash kept it lit for the whole burst; a 2-tick flash strobed
                // every tick makes every round its own flash.
                .withMuzzleFlashDurationInTicks(2)
                .withMuzzleFlashStrobeIntervalInTicks(1)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_M4RA_BATTLE_RIFLE_SHOOT)
                .build()
        )
        .build();

    /**
     * Tuned to match Old Painless's overheat point as a fraction of the drum, not in seconds. 2 heat a shot against 1
     * passive cooling nets 1 per tick, so it overheats after 420 ticks and 420 of its 800 rounds.
     * <p>
     * Its sustainable duty cycle is 50%; marine bursts with the 30-tick pause in GunStrategy stay below that, so marine
     * smartgunners never overheat. It has no hot-barrel texture, so {@code warningThreshold} carries the warning.
     */
    public static final GunConfig M56_SMARTGUN = GunConfig.builder()
        .withDurability(4096)
        // The first smart tracker. Frame, dwell and locked-shot bonuses live on the profile, so another smart weapon or
        // a bolt-on module is just a config block.
        .withTargetingProfile(
            GunTargetingProfile.builder()
                .withFrameSize(220, 180)
                // Half a second of holding the target before the lock circle completes.
                .withLockDwellTicks(10)
                .withRange(48.0D)
                .withLockedSpreadMultiplier(0.45F)
                .withArmourPenetration(0.20F)
                .withShowWeaponHeat(true)
                // The outline uses the MU/TH/UR HUD green so marked creature and frame read as one system. Only the
                // outline can be this colour: a vertex tint multiplies, so green is unreachable on a near-black
                // xenomorph. Strength stays 0 (tint off); raising it only darkens the body.
                .withHighlight(0x11B852, 0.0F)
                .build()
        )
        .withHeatProfile(
            GunHeatProfile.builder()
                .withDisplayName("M56 SMARTGUN")
                .withMaxHeat(420)
                .withHeatPerShot(2)
                .withPassiveCoolingPerTick(1)
                .withOverheatedCoolingPerTick(4)
                .withLockoutTicks(100)
                .withSmokeThreshold(0.30F)
                // Roughly four seconds of trigger left when it starts flashing.
                .withWarningThreshold(0.80F)
                .build()
        )
        .withMaximumAmmunition(800)
        .withReloadAmount(800)
        .withReloadTimeInTicks(20 * 4)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.DRUM_CARTRIDGE.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(1)
                .withDamage(2F * 2)
                .withRange(64)
                .withRecoil(1F)
                .withRecoilProfile(
                    new RecoilProfile(0.48F, 0.38F, 0.12F, 2.20F, 0.08F, 0.60F, new float[] { -0.45F, 0.40F, -0.20F, 0.55F, -0.30F })
                )
                // M56 Smartgun - long bursts; it is meant to shred.
                .withBurstRounds(16)
                // Twenty rounds a second cannot show as twenty flashes at twenty ticks a second; one tick lit, one dark
                // is the fastest blink that still reads as a flash.
                .withMuzzleFlashDurationInTicks(2)
                .withMuzzleFlashStrobeIntervalInTicks(1)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_M56_SMARTGUN_SHOOT)
                .build()
        )
        .build();

    public static final GunConfig M6B_ROCKET_LAUNCHER = GunConfig.builder()
        .withDurability(512)
        .withMaximumAmmunition(4)
        .withReloadTimeInTicks(20 * 4)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.ROCKET.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(60)
                .withDamage(8F * 2)
                .withRange(100)
                .withRecoil(12F)
                .withReloadFinishSound(HumanSoundEvents.WEAPON_M6B_ROCKET_LAUNCHER_RELOAD_FINISH)
                .withReloadStartSound(HumanSoundEvents.WEAPON_M6B_ROCKET_LAUNCHER_RELOAD_START)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_M6B_ROCKET_LAUNCHER_SHOOT)
                .withGunAttackAction(RocketProjectileGunAttackAction.INSTANCE)
                .build()
        )
        .build();

    public static final GunConfig M88_MOD_4_COMBAT_PISTOL = GunConfig.builder()
        .withDurability(1024)
        .withMaximumAmmunition(18)
        .withReloadTimeInTicks(10 * 2 + 10)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.SMALL_BULLET.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(5)
                .withDamage(3F * 1)
                .withRange(32)
                .withRecoil(0.35F)
                .withRecoilProfile(new RecoilProfile(0.42F, 0.20F, 0.06F, 0.55F, 0.24F, 0.60F, new float[] { 0.0F, 0.35F, -0.25F }))
                // A shot every 5 ticks against a 5-tick flash re-lit it the moment it went out, so rapid fire read as
                // one flash. 3 ticks lit leaves 2 dark between shots.
                .withMuzzleFlashDurationInTicks(3)
                .withReloadStartSound(HumanSoundEvents.WEAPON_M88_MOD_4_COMBAT_PISTOL_RELOAD)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_M88_MOD_4_COMBAT_PISTOL_SHOOT)
                .build()
        )
        .build();

    /**
     * Heat numbers carried over from the old hardcoded heat: 4 heat a shot against 1 passive cooling nets 3 per tick,
     * so continuous fire overheats at 140 ticks (840 of the drum's 1500 rounds). Sustainable duty cycle 25%, so marines
     * cook their barrels and smartgunners do not.
     * <p>
     * {@code warningThreshold} stays 0: the barrel already glows and smokes from 30% heat (OldPainlessHeatLayer).
     */
    public static final GunConfig OLD_PAINLESS = GunConfig.builder()
        .withAnimationDispatcher(OldPainlessAnimationDispatcher.INSTANCE)
        .withDurability(4096)
        .withHeatProfile(
            GunHeatProfile.builder()
                .withDisplayName("OLD PAINLESS")
                .withMaxHeat(420)
                .withHeatPerShot(4)
                .withPassiveCoolingPerTick(1)
                .withOverheatedCoolingPerTick(4)
                .withLockoutTicks(100)
                .withSmokeThreshold(0.30F)
                .build()
        )
        .withMaximumAmmunition(1500)
        .withReloadAmount(1500)
        .withReloadTimeInTicks(20 * 4)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.DRUM_CANNISTER.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(1)
                .withConsumedAmmunitionPerShot(6)
                .withDamage(2F * 2 * 2) // 1 half-heart * 2 hearts * 2 bonus damage multiplier
                .withRange(64)
                .withRecoilProfile(
                    new RecoilProfile(0.60F, 0.48F, 0.15F, 2.75F, 0.06F, 0.65F, new float[] { -0.40F, 0.35F, -0.25F, 0.55F, -0.50F })
                )
                // Old Painless spins up, then empties, so its bursts stay long: a 64-shot burst is a bit over three
                // seconds on the trigger before the pause.
                .withBurstRounds(64)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_OLD_PAINLESS_SHOOT)
                .withPrimaryShootSoundFrequencyInTicks(10)
                .withSecondaryShootSound(HumanSoundEvents.WEAPON_OLD_PAINLESS_SHOOT_SPINNING)
                .withSecondaryShootSoundFrequencyInTicks(30)
                .withShootDelayInTicks(20)
                .withShootFinishSound(HumanSoundEvents.WEAPON_OLD_PAINLESS_SHOOT_FINISH)
                .withShootStartSound(HumanSoundEvents.WEAPON_OLD_PAINLESS_SHOOT_START)
                .build()
        )
        .build();

    public static final GunConfig ZX_76_SHOTGUN = GunConfig.builder()
        .withDurability(1024)
        .withMaximumAmmunition(12)
        .withReloadTimeInTicks(20 * 3)
        .withAmmunitionItemSupplier(() -> Objects.requireNonNull(HumanItems.SHOTGUN_SHELL.get()))
        .withFireMode(
            FireModeConfig.builder()
                .withCooldownInTicks(20)
                .withDamage(8F * 2)
                .withKnockback(0.75F)
                .withRange(20)
                .withRecoil(8F)
                .withRecoilProfile(new RecoilProfile(2.85F, 1.05F, 0.50F, 4.20F, 0.22F, 0.72F, new float[] { 0.45F, -0.45F }))
                .withPelletCount(8)
                .withPelletSpreadDegrees(11.0F)
                .withDamageFalloff(0.30F, 0.15F)
                .withTracerFrequency(1)
                .withPrimaryShootSound(HumanSoundEvents.WEAPON_ZX_76_SHOTGUN_SHOOT)
                .build()
        )
        .build();
}
