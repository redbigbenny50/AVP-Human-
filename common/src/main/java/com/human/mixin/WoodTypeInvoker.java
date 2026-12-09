package com.human.mixin;

import net.minecraft.world.level.block.state.properties.WoodType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Opens {@code WoodType.register}, which is private in 1.21.1. Metal signs need it: the sign renderers build their
 * models from {@code WoodType.values()}, so an unregistered WoodType has no model and the renderer fails on it.
 */
@Mixin(WoodType.class)
public interface WoodTypeInvoker {

    @Invoker("register")
    static WoodType avp_human$register(WoodType woodType) {
        throw new AssertionError();
    }
}
