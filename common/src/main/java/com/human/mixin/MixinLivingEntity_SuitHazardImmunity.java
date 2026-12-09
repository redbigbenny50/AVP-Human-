package com.human.mixin;

import com.blib.api.common.entity.v1.BLibEntityPredicates;
import com.human.common.registry.tag.HumanItemTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Hazards the sealed suits shrug off that no armour tag can express. Ad Astra's acid rain is gated only by entity tags
 * and dealt as its own {@code ad_astra:acid_rain} damage, so with a full MK50 or pressure set that damage type is
 * refused here in {@code isInvulnerableTo}, before any hurt sound or knockback.
 * <p>
 * Matched by damage-type key, so Ad Astra is not needed at compile time. Oxygen, heat and cold go through Ad Astra's
 * own item tags instead.
 */
@Mixin(LivingEntity.class)
public abstract class MixinLivingEntity_SuitHazardImmunity {

    @Unique
    private static final ResourceKey<DamageType> AVP_HUMAN$ACID_RAIN = ResourceKey.create(
        Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath("ad_astra", "acid_rain")
    );

    /**
     * The suits also protect from Gigeresque's black goo and spores, which work through the {@code
     * gigeresque:dna_disintegration} and {@code gigeresque:neo_spore} effects; every source asks canBeAffected first,
     * so refusing the two effects here covers all of them. Matched by registry id, so Gigeresque is optional.
     */
    @Unique
    private static final ResourceLocation AVP_HUMAN$GIG_BLACK_GOO = ResourceLocation.fromNamespaceAndPath(
        "gigeresque",
        "dna_disintegration"
    );

    @Unique
    private static final ResourceLocation AVP_HUMAN$GIG_SPORE = ResourceLocation.fromNamespaceAndPath("gigeresque", "neo_spore");

    @Inject(method = "canBeAffected", at = @At("HEAD"), cancellable = true)
    private void avp_human$refuseGooAndSporesInSealedSuit(
        net.minecraft.world.effect.MobEffectInstance effectInstance,
        CallbackInfoReturnable<Boolean> cir
    ) {
        var id = effectInstance.getEffect().unwrapKey().map(ResourceKey::location).orElse(null);

        if (!AVP_HUMAN$GIG_BLACK_GOO.equals(id) && !AVP_HUMAN$GIG_SPORE.equals(id)) {
            return;
        }

        if (avp_human$inSealedSuit((LivingEntity) (Object) this)) {
            cir.setReturnValue(false);
        }
    }

    @Unique
    private static boolean avp_human$inSealedSuit(LivingEntity self) {
        return BLibEntityPredicates.hasFullArmorSetMatching(self, itemStack -> itemStack.is(HumanItemTags.MK50_ARMOR))
            || BLibEntityPredicates.hasFullArmorSetMatching(self, itemStack -> itemStack.is(HumanItemTags.PRESSURE_ARMOR));
    }

    @Inject(method = "isInvulnerableTo", at = @At("HEAD"), cancellable = true)
    private void avp_human$refuseAcidRainInSealedSuit(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (!source.typeHolder().unwrapKey().map(AVP_HUMAN$ACID_RAIN::equals).orElse(false)) {
            return;
        }

        var self = (LivingEntity) (Object) this;

        if (
            BLibEntityPredicates.hasFullArmorSetMatching(self, itemStack -> itemStack.is(HumanItemTags.MK50_ARMOR))
                || BLibEntityPredicates.hasFullArmorSetMatching(self, itemStack -> itemStack.is(HumanItemTags.PRESSURE_ARMOR))
        ) {
            cir.setReturnValue(true);
        }
    }
}
