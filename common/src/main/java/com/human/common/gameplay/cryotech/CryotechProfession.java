package com.human.common.gameplay.cryotech;

import com.human.HumanResources;
import com.human.common.gameplay.entity.living.human.colonist.ColonistEntity;
import com.human.common.gameplay.entity.living.human.colonist.ColonistProfession;
import com.human.common.gameplay.entity.living.human.colonist.ColonistTrades;
import com.human.common.registry.init.HumanChemicals;
import com.human.common.registry.init.HumanCryotech;
import com.human.common.registry.init.HumanManuals;
import com.human.common.registry.init.item.HumanBlockItems;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;
import java.util.function.Supplier;

/**
 * The Cryotech colonist, worked at the Cryo Station. His outfit is armour on the colonist like the other professions:
 * red-lensed goggles, a white insulated lab coat, gloves and a frosted canister at the hip. He sells cryo gear and his
 * book, buys freezing supplies and empty Aluminum Tanks, and offers the W-Y faction license as his last trade.
 */
public final class CryotechProfession implements ColonistProfession {

    public static final CryotechProfession INSTANCE = new CryotechProfession();

    private static final ResourceLocation ID = HumanResources.location("cryotech");

    /** Trades before a restock - a vanilla villager's usual. */
    private static final int MAX_USES = 16;

    private CryotechProfession() {}

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean isWorkstation(BlockState state) {
        return state.is(HumanCryotech.STATION.get());
    }

    @Override
    public Component title() {
        return Component.translatable("entity.avp_human.colonist.cryotech");
    }

    @Override
    public Map<EquipmentSlot, ItemStack> outfit() {
        return Map.of(
            EquipmentSlot.HEAD,
            new ItemStack(HumanCryotech.GOGGLES.get()),
            EquipmentSlot.CHEST,
            new ItemStack(HumanCryotech.COAT.get()),
            EquipmentSlot.LEGS,
            new ItemStack(HumanCryotech.COAT_TAILS.get())
        );
    }

    @Override
    public MerchantOffers createOffers(ColonistEntity colonist) {
        var offers = new MerchantOffers();

        // SELLS - cryo ingredients, cryotank blocks, controllers, conduits and rubber.
        sell(offers, 3, HumanItems.CRYOGEL, 4);
        sell(offers, 4, HumanItems.CRYOFLUID_BUCKET, 1);
        sell(offers, 10, HumanItems.POWDER_SNOW_CANISTER, 1);
        sell(offers, 3, () -> Items.BLUE_ICE, 4);
        sell(offers, 2, HumanItems.RUBBER_GLOBULE, 8);
        sell(offers, 10, HumanBlockItems.CRYOTANK, 8);
        sell(offers, 4, HumanBlockItems.CRYOCONDUIT, 16);
        sell(offers, 24, HumanBlockItems.CRYOTUBE_CONTROLLER, 1);
        sell(offers, 10, HumanChemicals.CRYO_TANK, 1);
        // His book, The Cold Shoulder: Cryogenics and You.
        sell(offers, 10, HumanManuals.THE_COLD_SHOULDER, 1);

        // BUYS - what he freezes with. A powder snow bucket's empty bucket goes back to the player
        // (ColonistTrades.returnContainers, from ColonistEntity.notifyTrade).
        buy(offers, () -> Items.ICE, 16, 1);
        buy(offers, () -> Items.PACKED_ICE, 8, 1);
        // 16, not 32: snowballs stack to 16, so 32 could never fit the trade slot.
        buy(offers, () -> Items.SNOWBALL, 16, 1);
        buy(offers, () -> Items.SLIME_BALL, 8, 1);
        buy(offers, () -> Items.POWDER_SNOW_BUCKET, 1, 1);
        buy(offers, HumanChemicals.ALUMINUM_TANK, 1, 2);

        ColonistTrades.addWyLicense(offers);

        return offers;
    }

    private static void sell(MerchantOffers offers, int emeralds, Supplier<? extends ItemLike> item, int count) {
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(item.get(), count), MAX_USES, 2, 0.05F));
    }

    private static void buy(MerchantOffers offers, Supplier<? extends ItemLike> item, int count, int emeralds) {
        offers.add(new MerchantOffer(new ItemCost(item.get(), count), new ItemStack(Items.EMERALD, emeralds), MAX_USES, 2, 0.05F));
    }
}
