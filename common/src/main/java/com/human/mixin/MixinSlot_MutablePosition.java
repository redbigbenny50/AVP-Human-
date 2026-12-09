package com.human.mixin;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Makes a slot's screen position writable so scrolling containers move slots instead of remapping indices. A
 * click packet carries only the menu slot index, so remapping could drop items in the wrong slot under lag. Widens
 * two fields; no behaviour change.
 */
@Mixin(Slot.class)
public interface MixinSlot_MutablePosition {

    @Mutable
    @Accessor("x")
    void setX(int x);

    @Mutable
    @Accessor("y")
    void setY(int y);
}
