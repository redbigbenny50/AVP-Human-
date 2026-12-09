package com.human.common.gameplay.item.gun.targeting;

import com.human.HumanResources;
import net.minecraft.resources.ResourceLocation;

/**
 * The shared sound set every smart tracker defaults to. Plain ids, not {@code HumanSoundEvents} holders: GunData loads
 * this during static init, before the registry may be ready; the overlay resolves the SoundEvent at play time. Assets
 * are under {@code item/smart_hud/}, since the tracker is shared by every gun with a smart module.
 */
public final class SmartHudSounds {

    public static final ResourceLocation BOOT = HumanResources.location("item.smart_hud.boot");

    public static final ResourceLocation ACQUIRE = HumanResources.location("item.smart_hud.acquire");

    public static final ResourceLocation LOCK = HumanResources.location("item.smart_hud.lock");

    public static final ResourceLocation LOCK_LOST = HumanResources.location("item.smart_hud.lock_lost");

    private SmartHudSounds() {
        throw new UnsupportedOperationException();
    }
}
