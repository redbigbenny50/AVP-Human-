package com.human.common.gameplay.item.gun.targeting;

import com.human.HumanResources;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Named targeting profiles, so a smart module stores a small id instead of a copy of every tuning value. An id keeps
 * the stack component tiny and lets a balance pass reach modules already crafted.
 */
public final class GunTargetingProfiles {

    private static final Map<ResourceLocation, GunTargetingProfile> PROFILES = new HashMap<>();

    /**
     * The bolt-on module's own profile, deliberately weaker than a purpose-built smart weapon. No item uses it yet; the
     * module item is later work.
     */
    public static final ResourceLocation SMART_MODULE = register(
        HumanResources.location("smart_module"),
        GunTargetingProfile.builder()
            .withFrameSize(150, 120)
            .withLockDwellTicks(18)
            .withRange(32.0D)
            .withLockedSpreadMultiplier(0.70F)
            .withArmourPenetration(0.08F)
            // A gun wearing a bolt-on module usually has no barrel temperature to report.
            .withShowWeaponHeat(false)
            .build()
    );

    public static ResourceLocation register(ResourceLocation id, GunTargetingProfile profile) {
        PROFILES.put(id, profile);
        return id;
    }

    public static @Nullable GunTargetingProfile get(@Nullable ResourceLocation id) {
        return id == null ? null : PROFILES.get(id);
    }

    private GunTargetingProfiles() {
        throw new UnsupportedOperationException();
    }
}
