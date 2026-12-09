package com.human.mixin;

import com.human.common.registry.init.HumanVillagerProfessions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashSet;
import java.util.List;

/**
 * The commissary offers every trade of each level it reaches, not vanilla's two at random, so the sentry turret and
 * USCM license never depend on luck. A loaded commissary gains missing trades for its levels. Trades match by items
 * only (turret stacks carry a random {@code AZ_ID}), and duplicates are removed on load, keeping the first with its
 * uses.
 */
@Mixin(Villager.class)
public abstract class MixinVillager_CommissaryTrades extends AbstractVillager {

    @Shadow
    public abstract VillagerData getVillagerData();

    protected MixinVillager_CommissaryTrades(EntityType<? extends AbstractVillager> type, Level level) {
        super(type, level);
    }

    /** Vanilla asks for 2 offers per level; the picker stops when a level runs out, so this gives them all. */
    @ModifyArg(
        method = "updateTrades",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/npc/Villager;addOffersFromItemListings(Lnet/minecraft/world/item/trading/MerchantOffers;[Lnet/minecraft/world/entity/npc/VillagerTrades$ItemListing;I)V"
        ),
        index = 2
    )
    private int avp_human$everyCommissaryTrade(int count) {
        return avp_human$isCommissary() ? Integer.MAX_VALUE : count;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void avp_human$addMissingCommissaryTrades(CompoundTag compound, CallbackInfo ci) {
        if (offers == null || level().isClientSide || !avp_human$isCommissary()) {
            return;
        }

        // Drop duplicate trades left by the old stack-based check (keeps the first, which holds the uses).
        var seen = new HashSet<List<Object>>();
        offers.removeIf(saved -> !seen.add(avp_human$key(saved)));

        var data = getVillagerData();
        var byLevel = VillagerTrades.TRADES.get(data.getProfession());

        if (byLevel == null) {
            return;
        }

        for (int tradeLevel = 1; tradeLevel <= data.getLevel(); tradeLevel++) {
            var listings = byLevel.get(tradeLevel);

            if (listings == null) {
                continue;
            }

            for (var listing : listings) {
                var offer = listing.getOffer(this, random);

                if (offer != null && seen.add(avp_human$key(offer))) {
                    offers.add(offer);
                }
            }
        }
    }

    @Unique
    private boolean avp_human$isCommissary() {
        return getVillagerData().getProfession() == HumanVillagerProfessions.COMMISSARY.get();
    }

    /**
     * What identifies a commissary trade: the item sold and the item it costs. Not components: identity items (the
     * sentry turret, any gun) get a new random id on every stack.
     */
    @Unique
    private static List<Object> avp_human$key(MerchantOffer offer) {
        return List.of(offer.getResult().getItem(), offer.getItemCostA().item().value());
    }
}
