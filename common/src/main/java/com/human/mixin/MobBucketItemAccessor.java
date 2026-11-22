package com.human.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.MobBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Nov 2 - which creature a fish bucket holds (vanilla keeps it in a private field), for the aquarium. */
@Mixin(MobBucketItem.class)
public interface MobBucketItemAccessor {

    @Accessor("type")
    EntityType<?> avp_human$getType();
}
