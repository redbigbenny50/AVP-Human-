package com.human.mixin.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Nov 18 - whether a {@link BufferBuilder} is still taking vertices. {@code TintedVertexConsumer} (the smartgun's
 * locked-target highlight) checks it so it can fetch a fresh buffer when the one it was writing to has been closed
 * partway through a model, instead of crashing with "Not building!".
 */
@Mixin(BufferBuilder.class)
public interface BufferBuilderAccessor {

    @Accessor("building")
    boolean avp_human$isBuilding();
}
