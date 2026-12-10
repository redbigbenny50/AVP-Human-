package com.human.mixin;

import com.human.common.gameplay.freeze.FrozenSolid;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.animal.Turtle;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.npc.AbstractVillager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The frozen-mob lead exception of {@code MixinMob_FrozenSolid}, for the vanilla mobs whose own canBeLeashed refuses a
 * lead without asking Mob's (villagers and wandering traders, pandas, turtles, fish and squid, bats, angry wolves).
 * Without this a frozen villager could not be led away, though any frozen hostile could.
 */
@Mixin({ AbstractVillager.class, Panda.class, Turtle.class, WaterAnimal.class, AmbientCreature.class, Wolf.class })
public abstract class MixinMob_FrozenLeashOverrides {

    @Inject(method = "canBeLeashed", at = @At("HEAD"), cancellable = true)
    private void avp_human$frozenCanBeLeashed(CallbackInfoReturnable<Boolean> callback) {
        if (!FrozenSolid.isAskingVanillaLeashRule() && FrozenSolid.isFrozen((LivingEntity) (Object) this)) {
            callback.setReturnValue(true);
        }
    }
}
