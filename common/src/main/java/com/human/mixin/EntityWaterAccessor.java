package com.human.mixin;

import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Nov 2 - lets the aquarium mark its display fish as swimming. Vanilla's fish renderers turn a fish on its side when
 * {@code isInWater()} is false (checked in CodRenderer), and that reads this field.
 */
@Mixin(Entity.class)
public interface EntityWaterAccessor {

    @Accessor("wasTouchingWater")
    void avp_human$setWasTouchingWater(boolean value);
}
