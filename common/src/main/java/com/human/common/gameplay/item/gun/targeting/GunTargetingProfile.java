package com.human.common.gameplay.item.gun.targeting;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Everything the smart targeting system needs to know about one weapon's tracker. Nothing here is named for the
 * smartgun: other weapons and a bolt-on smart module may get trackers, so a difference belongs in a field here, never
 * {@code if (item == SMARTGUN)}. Resolved from the stack, not the item (see {@link SmartTargeting}).
 */
public record GunTargetingProfile(
    int frameWidth,
    int frameHeight,
    int lockDwellTicks,
    double range,
    float lockedSpreadMultiplier,
    float armourPenetration,
    boolean showWeaponHeat,
    int highlightColor,
    float highlightStrength,
    ResourceLocation bootSound,
    ResourceLocation acquireSound,
    ResourceLocation lockSound,
    ResourceLocation lockLostSound
) {

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {

        private int frameWidth = 220;

        private int frameHeight = 180;

        private int lockDwellTicks = 10;

        private double range = 48.0D;

        private float lockedSpreadMultiplier = 0.45F;

        private float armourPenetration = 0.20F;

        private boolean showWeaponHeat = true;

        private int highlightColor = 0xFFB347;

        private float highlightStrength = 0.55F;

        private @Nullable ResourceLocation bootSound;

        private @Nullable ResourceLocation acquireSound;

        private @Nullable ResourceLocation lockSound;

        private @Nullable ResourceLocation lockLostSound;

        private Builder() {}

        /**
         * Size of the acquisition frame in GUI pixels. The frame is the acquisition rule: a target acquires if it
         * projects inside it, so what the player sees and what the weapon takes always agree at any field of view.
         */
        public Builder withFrameSize(int frameWidth, int frameHeight) {
            this.frameWidth = frameWidth;
            this.frameHeight = frameHeight;
            return this;
        }

        /**
         * How long a target must stay in the frame before the lock circle completes. A zero-dwell lock would be free
         * and let the circle strobe between two targets.
         */
        public Builder withLockDwellTicks(int lockDwellTicks) {
            this.lockDwellTicks = lockDwellTicks;
            return this;
        }

        public Builder withRange(double range) {
            this.range = range;
            return this;
        }

        /** Multiplier applied to spread while locked. Lower is tighter; 1.0F is no benefit. */
        public Builder withLockedSpreadMultiplier(float lockedSpreadMultiplier) {
            this.lockedSpreadMultiplier = lockedSpreadMultiplier;
            return this;
        }

        /**
         * Fraction of the target's armour a locked shot ignores. Not used yet. Kept per profile so a bolt-on module
         * never inherits the smartgun's penetration.
         */
        public Builder withArmourPenetration(float armourPenetration) {
            this.armourPenetration = armourPenetration;
            return this;
        }

        /**
         * Whether the weapon block draws a heat gauge. A gun with no heat leaves no gap: the reserve block below moves
         * up.
         */
        public Builder withShowWeaponHeat(boolean showWeaponHeat) {
            this.showWeaponHeat = showWeaponHeat;
            return this;
        }

        /**
         * Colour and strength of the tint over the locked target. Strength is a blend: 1.0 is a flat silhouette, about
         * half keeps the model readable, 0 disables the highlight.
         */
        public Builder withHighlight(int highlightColor, float highlightStrength) {
            this.highlightColor = highlightColor;
            this.highlightStrength = highlightStrength;
            return this;
        }

        /**
         * Sounds are fields: every smart weapon defaults to the shared {@code item/smart_hud/} set, and a weapon
         * wanting its own names different events here.
         */
        public Builder withSounds(
            ResourceLocation bootSound,
            ResourceLocation acquireSound,
            ResourceLocation lockSound,
            ResourceLocation lockLostSound
        ) {
            this.bootSound = bootSound;
            this.acquireSound = acquireSound;
            this.lockSound = lockSound;
            this.lockLostSound = lockLostSound;
            return this;
        }

        public GunTargetingProfile build() {
            return new GunTargetingProfile(
                frameWidth,
                frameHeight,
                lockDwellTicks,
                range,
                lockedSpreadMultiplier,
                armourPenetration,
                showWeaponHeat,
                highlightColor,
                Math.max(0.0F, Math.min(1.0F, highlightStrength)),
                bootSound == null ? SmartHudSounds.BOOT : bootSound,
                acquireSound == null ? SmartHudSounds.ACQUIRE : acquireSound,
                lockSound == null ? SmartHudSounds.LOCK : lockSound,
                lockLostSound == null ? SmartHudSounds.LOCK_LOST : lockLostSound
            );
        }
    }
}
