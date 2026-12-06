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
 * The Cryotech, worked at the Cryo Station ([stated] Dec 2: "another profession for colonists called the cryotech.
 * Their trades would be cryo based items and can by fuel"). His outfit, as armour on the colonist like the other
 * professions: red-lensed goggles worn over the eyes on a black strap, a white insulated lab coat with an ice-blue
 * collar and cuffs, a cryo badge, black gloves, and a frosted canister clipped at the hip.
 * <h2>TRADES</h2>
 * <ul>
 * <li>SELLS Cryogel, a Cryofluid bucket, a Powder Snow Canister, Blue Ice, Rubber Globules, Cryotanks, Cryoconduit, a
 * Cryotube Controller, a filled Cryo Tank and his book, The Cold Shoulder.</li>
 * <li>BUYS ice, packed ice, snowballs, slime balls, powder snow buckets (the bucket comes back) and empty Aluminum
 * Tanks.</li>
 * <li>[stated] Nov 17 - like every colonist, the W-Y faction license as his last trade.</li>
 * </ul>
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

        // SELLS - [stated] Dec 3: "cryo stuff ingredients and cryotank blocks and controllers and conduits maybe even
        // rubber". Cryofluid 4, powder snow canister 10, no fuel tank, no powder snow bucket.
        sell(offers, 3, HumanItems.CRYOGEL, 4);
        sell(offers, 4, HumanItems.CRYOFLUID_BUCKET, 1);
        sell(offers, 10, HumanItems.POWDER_SNOW_CANISTER, 1);
        sell(offers, 3, () -> Items.BLUE_ICE, 4);
        sell(offers, 2, HumanItems.RUBBER_GLOBULE, 8);
        sell(offers, 10, HumanBlockItems.CRYOTANK, 8);
        sell(offers, 4, HumanBlockItems.CRYOCONDUIT, 16);
        sell(offers, 24, HumanBlockItems.CRYOTUBE_CONTROLLER, 1);
        sell(offers, 10, HumanChemicals.CRYO_TANK, 1);
        // [stated] Dec 3 - his book, The Cold Shoulder: Cryogenics and You.
        sell(offers, 10, HumanManuals.THE_COLD_SHOULDER, 1);

        // BUYS - what he freezes with. [stated] Dec 3: a powder snow bucket for an emerald, and the empty bucket goes
        // back to the player (ColonistTrades.returnContainers, from ColonistEntity.notifyTrade).
        buy(offers, () -> Items.ICE, 16, 1);
        buy(offers, () -> Items.PACKED_ICE, 8, 1);
        // Dec 3 - 16, not 32: snowballs stack to 16, so 32 could never fit the trade slot.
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
