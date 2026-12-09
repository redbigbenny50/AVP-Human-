package com.human.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Whether a {@link BufferBuilder} is still taking vertices. {@code TintedVertexConsumer} checks it to fetch a
 * fresh buffer when its current one was closed mid-model, instead of crashing with "Not building!".
 */
@Mixin(BufferBuilder.class)
public interface BufferBuilderAccessor {

    @Accessor("building")
    boolean avp_human$isBuilding();
}
