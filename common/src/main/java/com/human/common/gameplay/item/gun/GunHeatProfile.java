package com.human.common.gameplay.item.gun;

import org.jetbrains.annotations.Nullable;

/**
 * Per-gun overheat tuning; a gun with no profile on its {@link GunConfig} has no heat at all. Cooling runs every tick
 * from {@code inventoryTick}, so what matters is {@code heatPerShot} minus {@code passiveCoolingPerTick}: continuous
 * fire overheats in {@code maxHeat / (heatPerShot - passiveCoolingPerTick)} ticks, and below a duty cycle of
 * {@code passiveCoolingPerTick / heatPerShot} the gun never overheats. Rounds per shot are not heat per shot (Old
 * Painless spends six a trigger tick); see {@link GunData} for what each gun was tuned against.
 */
public record GunHeatProfile(
    String displayName,
    int lockoutTicks,
    int maxHeat,
    int heatPerShot,
    int overheatedCoolingPerTick,
    int passiveCoolingPerTick,
    float smokeThreshold,
    float warningThreshold
) {

    /**
     * Built, not constructed positionally: most fields are ints in the same range, so name every value at the call
     * site.
     */
    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {

        private String displayName = "";

        private int lockoutTicks = 100;

        private int maxHeat = 420;

        private int heatPerShot = 4;

        private int overheatedCoolingPerTick = 4;

        private int passiveCoolingPerTick = 1;

        private float smokeThreshold = 0.30F;

        private float warningThreshold;

        private Builder() {}

        /** Shown in the action bar, upper-cased by the caller's own wording: "OLD PAINLESS", "M56 SMARTGUN". */
        public Builder withDisplayName(String displayName) {
            this.displayName = displayName;
            return this;
        }

        /** How long the item cooldown holds after an overheat. */
        public Builder withLockoutTicks(int lockoutTicks) {
            this.lockoutTicks = lockoutTicks;
            return this;
        }

        public Builder withMaxHeat(int maxHeat) {
            this.maxHeat = maxHeat;
            return this;
        }

        public Builder withHeatPerShot(int heatPerShot) {
            this.heatPerShot = heatPerShot;
            return this;
        }

        public Builder withOverheatedCoolingPerTick(int overheatedCoolingPerTick) {
            this.overheatedCoolingPerTick = overheatedCoolingPerTick;
            return this;
        }

        public Builder withPassiveCoolingPerTick(int passiveCoolingPerTick) {
            this.passiveCoolingPerTick = passiveCoolingPerTick;
            return this;
        }

        /** Fraction of maxHeat above which the barrels smoke. */
        public Builder withSmokeThreshold(float smokeThreshold) {
            this.smokeThreshold = smokeThreshold;
            return this;
        }

        /**
         * Fraction of maxHeat above which a flashing action-bar warning appears. Zero disables the warning entirely,
         * which is what a gun with a visible red-hot barrel wants - it already tells the player.
         */
        public Builder withWarningThreshold(float warningThreshold) {
            this.warningThreshold = warningThreshold;
            return this;
        }

        public GunHeatProfile build() {
            if (heatPerShot <= passiveCoolingPerTick) {
                throw new IllegalStateException(
                    "A gun whose heat per shot does not exceed its passive cooling can never overheat."
                );
            }

            return new GunHeatProfile(
                displayName,
                lockoutTicks,
                maxHeat,
                heatPerShot,
                overheatedCoolingPerTick,
                passiveCoolingPerTick,
                smokeThreshold,
                warningThreshold
            );
        }
    }

    public @Nullable String overheatedMessage() {
        return displayName.isEmpty() ? null : displayName + " OVERHEATED - COOLING";
    }

    public @Nullable String overheatingMessage() {
        return displayName.isEmpty() ? null : displayName + " OVERHEATING";
    }
}
