package com.human.common.gameplay.item.gun.targeting;

import com.human.common.gameplay.item.GunItem;
import com.human.common.registry.init.HumanDataComponents;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The one place a targeting profile is resolved from a stack. Stack first, then the gun's own profile, so a bolt-on
 * module can give a tracker to a gun whose {@code GunConfig} has none, or override a native one. Never test the item
 * identity at a call site; add a field to {@link GunTargetingProfile} instead.
 */
public final class SmartTargeting {

    /** Returns the tracker this stack should draw, or null if it has none. */
    public static @Nullable GunTargetingProfile resolve(ItemStack itemStack) {
        if (itemStack.isEmpty()) {
            return null;
        }

        var moduleProfileId = itemStack.get(HumanDataComponents.SMART_MODULE.get());

        if (moduleProfileId != null) {
            var moduleProfile = GunTargetingProfiles.get(moduleProfileId);

            if (moduleProfile != null) {
                return moduleProfile;
            }
        }

        return itemStack.getItem() instanceof GunItem gunItem ? gunItem.getGunConfig().targetingProfile() : null;
    }

    public static boolean hasTracker(ItemStack itemStack) {
        return resolve(itemStack) != null;
    }

    private SmartTargeting() {
        throw new UnsupportedOperationException();
    }
}
