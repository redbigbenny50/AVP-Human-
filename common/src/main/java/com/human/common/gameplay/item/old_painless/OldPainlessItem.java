package com.human.common.gameplay.item.old_painless;

import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.gun.GunData;
import com.human.common.gameplay.item.gun.GunHeat;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class OldPainlessItem extends GunItem {

    public OldPainlessItem() {
        super(GunData.OLD_PAINLESS);
    }

    /**
     * Barrel spin phase: spins while fire is held, stops on release, locks up on overheat. State only - the barrels are
     * turned procedurally by {@code OldPainlessItemRenderer}; also driving clips put two things on one bone. Kept on the
     * stack (synced), not in a field, because item instances are shared by every wielder.
     */
    private static final int SPIN_PHASE_STOPPED = 0;

    private static final int SPIN_PHASE_SPINNING_UP = 1;

    private static final int SPIN_PHASE_LOOPING = 2;

    /**
     * Matches the gun's 20-tick shoot delay ({@code GunData.OLD_PAINLESS}), so the hand-off to the loop lands when the
     * first round comes out. Don't change it to the spin-up clip's length (13.3 ticks); the clip holds its last frame.
     */
    private static final int SPIN_UP_TICKS = 20;

    @Override
    public void onUseTick(@NotNull Level level, @NotNull LivingEntity livingEntity, @NotNull ItemStack itemStack, int tickCountdown) {
        // Players return here: onUseTick runs while aiming, not firing, so spinning here wound the barrels on aim. A
        // player's trigger reaches the gun through onFired() instead; marines fire from here and still need the spin.
        if (livingEntity instanceof Player) {
            return;
        }

        var tickProgress = Math.abs(START_TICK_PROGRESS - tickCountdown);

        tickSpin(itemStack, level, tickProgress);

        fire(level, livingEntity, itemStack, tickProgress);
    }

    /**
     * Called from the server fire path, the only thing a player's trigger reaches (players fire with the attack button,
     * not by using the item). Must stay server-side: the spin phase syncs on the held stack, so other players see the
     * barrels turn too.
     */
    public void onFired(ItemStack itemStack, Entity shooter, int tickProgress) {
        if (shooter.level().isClientSide) {
            return;
        }

        itemStack.set(HumanDataComponents.OLD_PAINLESS_LAST_FIRE_TICK.get(), shooter.tickCount);
        tickSpin(itemStack, shooter.level(), tickProgress);
    }

    /**
     * Drives spin-up to loop while firing, and on overheat resets to stopped so the barrels seize and wind up from cold
     * when the lockout ends. Uses {@code GunHeat.isOverheated}, the same flag the heat layer renders from.
     */
    private void tickSpin(ItemStack itemStack, Level level, int tickProgress) {
        var phase = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), SPIN_PHASE_STOPPED);

        if (GunHeat.isOverheated(itemStack, level)) {
            if (phase != SPIN_PHASE_STOPPED) {
                stopSpin(itemStack);
            }

            return;
        }

        if (phase == SPIN_PHASE_STOPPED) {
            itemStack.set(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), SPIN_PHASE_SPINNING_UP);
            return;
        }

        // Driven by tickProgress, not our own counter: it restarts at 0 on each fresh use, so re-holding replays the
        // wind-up.
        if (phase == SPIN_PHASE_SPINNING_UP && tickProgress >= SPIN_UP_TICKS) {
            itemStack.set(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), SPIN_PHASE_LOOPING);
        }
    }

    private void stopSpin(ItemStack itemStack) {
        itemStack.set(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), SPIN_PHASE_STOPPED);
        // Stamped so OldPainlessItemRenderer can coast the barrels down instead of stopping them dead.
        itemStack.set(HumanDataComponents.OLD_PAINLESS_SPIN_DOWN_TICK.get(), 0);
    }

    @Override
    public void releaseUsing(@NotNull ItemStack itemStack, @NotNull Level level, @NotNull LivingEntity livingEntity, int tickCountdown) {
        // Let go of fire - wind down. Guarded so a release with the barrels already stopped does not re-trigger the
        // spin-down from cold.
        if (itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), SPIN_PHASE_STOPPED) != SPIN_PHASE_STOPPED) {
            stopSpin(itemStack);
        }

        super.releaseUsing(itemStack, level, livingEntity, tickCountdown);
    }

    @Override
    protected void playUseAnimations(Entity shooter, ItemStack itemStack) {}

    @Override
    public void inventoryTick(@NotNull ItemStack itemStack, @NotNull Level level, @NotNull Entity entity, int slotId, boolean selected) {
        // Cooling and smoke are ticked by GunItem.inventoryTick for any gun with a heat profile; ticking them here too
        // would double passive cooling.
        super.inventoryTick(itemStack, level, entity, slotId, selected);

        if (!level.isClientSide) {
            tickSpinDownTimeout(itemStack, entity);
            tickSpinDownCoast(itemStack);
        }
    }

    /**
     * Winds the barrels down once the trigger is clearly released. A timeout is the only option, since
     * {@code releaseUsing} never fires for a player's gun; the {@value #SPIN_DOWN_GRACE_TICKS}-tick grace rides out a
     * late payload without making letting go feel delayed.
     */
    private void tickSpinDownTimeout(ItemStack itemStack, Entity holder) {
        var phase = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), SPIN_PHASE_STOPPED);

        if (phase == SPIN_PHASE_STOPPED) {
            return;
        }

        var lastFireTick = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_LAST_FIRE_TICK.get(), 0);

        if (holder.tickCount - lastFireTick > SPIN_DOWN_GRACE_TICKS) {
            stopSpin(itemStack);
        }
    }

    /** How many ticks without a shot count as "let go of the trigger". */
    private static final int SPIN_DOWN_GRACE_TICKS = 4;

    /**
     * Advances the coast-down counter the renderer ramps speed from; without it the barrels never stop. Stops counting
     * past the ramp so the value can't run away.
     */
    private void tickSpinDownCoast(ItemStack itemStack) {
        if (itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_PHASE.get(), SPIN_PHASE_STOPPED) != SPIN_PHASE_STOPPED) {
            return;
        }

        var elapsed = itemStack.getOrDefault(HumanDataComponents.OLD_PAINLESS_SPIN_DOWN_TICK.get(), SPIN_DOWN_COAST_TICKS);

        if (elapsed < SPIN_DOWN_COAST_TICKS) {
            itemStack.set(HumanDataComponents.OLD_PAINLESS_SPIN_DOWN_TICK.get(), elapsed + 1);
        }
    }

    /** Must match SPIN_DOWN_TICKS in OldPainlessItemRenderer: they are two halves of one ramp. */
    private static final int SPIN_DOWN_COAST_TICKS = 14;
}
