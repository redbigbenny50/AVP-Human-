package com.human.common.gameplay.entity.living.human.colonist;

import com.human.HumanResources;
import com.human.common.registry.init.HumanBlocks;
import com.human.common.registry.init.item.HumanArmorItems;
import com.human.common.registry.init.item.HumanItems;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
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
 * avp_human's own colonist job, worked at the ELECTRONICS WORKSTATION.
 * <p>
 * [stated] Sep 30: "sells bulk electronics, buys further tree crafted electronics or raw materials like redstone, gold,
 * silicon". Normal clothes, plus an electrician's jacket and hard hat.
 * </p>
 * <h2>PRICES</h2> Emeralds, as vanilla's villagers use. Every item he both sells and buys back is bought for LESS than
 * he sells it, so no loop between the two ever makes emeralds.
 */
public final class ElectricianProfession implements ColonistProfession {

    public static final ElectricianProfession INSTANCE = new ElectricianProfession();

    private static final ResourceLocation ID = HumanResources.location("electrician");

    /** Trades before a restock - a vanilla villager's usual. */
    private static final int MAX_USES = 16;

    private ElectricianProfession() {}

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean isWorkstation(BlockState state) {
        return state.is(HumanBlocks.ELECTRONICS_WORKSTATION.get());
    }

    @Override
    public Component title() {
        return Component.translatable("entity.avp_human.colonist.electrician");
    }

    @Override
    public Map<EquipmentSlot, ItemStack> outfit() {
        return Map.of(
            EquipmentSlot.HEAD,
            new ItemStack(HumanArmorItems.ELECTRICIAN_HARD_HAT.get()),
            EquipmentSlot.CHEST,
            new ItemStack(HumanArmorItems.ELECTRICIAN_JACKET.get())
        );
    }

    @Override
    public MerchantOffers createOffers(ColonistEntity colonist) {
        var offers = new MerchantOffers();

        // SELLS - components in bulk.
        // [stated] Nov 26 - "update ... colonist sales to reflect the new recipes and costs": the electronics now craft
        // in bigger batches (transistors, regulators and LEDs 4, capacitors, chips and RAM 2) and the SSD takes one
        // RAM,
        // so each price falls with what the part now costs to make. Colonists already in a world pick these up too
        // (ColonistEntity reconciles saved offers).
        sell(offers, 2, HumanItems.RESISTOR, 16);
        sell(offers, 2, HumanItems.DIODE, 16);
        sell(offers, 3, HumanItems.TRANSISTOR, 16);
        sell(offers, 4, HumanItems.LED, 16);
        sell(offers, 4, HumanItems.CAPACITOR, 8);
        sell(offers, 4, HumanItems.REGULATOR, 8);
        sell(offers, 8, HumanItems.INTEGRATED_CIRCUIT, 4);
        sell(offers, 8, HumanItems.SERVO, 4);
        sell(offers, 8, HumanItems.LED_DISPLAY, 1);
        sell(offers, 10, HumanItems.CPU, 1);
        // [stated] Oct 2: the computer parts - priced by what goes into them.
        sell(offers, 7, HumanItems.RAM, 1);
        sell(offers, 14, HumanItems.MOTHERBOARD, 1);
        sell(offers, 14, HumanItems.SSD, 1);
        // [stated] Nov 13: he always stocks the company's electronics manual.
        sell(offers, 8, com.human.common.registry.init.HumanManuals.BUILDING_BETTER_WORLDS_2, 1);
        // [stated] Nov 1: the W-Y sentry turret skin kit comes from a colonist trade.
        offers.add(
            new MerchantOffer(
                new ItemCost(Items.EMERALD, 12),
                com.human.common.gameplay.item.SkinKitItem.of(
                    com.human.common.registry.init.item.HumanItems.SKIN_KIT.get(),
                    com.human.HumanResources.location("weyland_yutani")
                ),
                MAX_USES,
                10,
                0.05F
            )
        );

        // BUYS - raw materials...
        buy(offers, () -> Items.REDSTONE, 24, 1);
        buy(offers, () -> Items.GOLD_INGOT, 4, 1);
        buy(offers, () -> Items.COPPER_INGOT, 12, 1);
        buy(offers, HumanItems.SILICON::get, 16, 1);

        // ...and components further up the tree, for less than he sells them (Nov 26: rescaled with the sale prices).
        buy(offers, HumanItems.INTEGRATED_CIRCUIT::get, 2, 2);
        buy(offers, HumanItems.LED_DISPLAY::get, 1, 3);
        buy(offers, HumanItems.CPU::get, 1, 4);
        buy(offers, HumanItems.RAM::get, 1, 3);
        buy(offers, HumanItems.MOTHERBOARD::get, 1, 6);
        buy(offers, HumanItems.SSD::get, 1, 6);
        buy(offers, HumanItems.SMART_RECEIVER::get, 1, 9);

        // [stated] Oct 13: the W-Y faction license, 32 diamonds. [stated] Nov 17: every colonist sells it, last.
        ColonistTrades.addWyLicense(offers);

        return offers;
    }

    private static void sell(MerchantOffers offers, int emeralds, Supplier<? extends Item> item, int count) {
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(item.get(), count), MAX_USES, 2, 0.05F));
    }

    private static void buy(MerchantOffers offers, Supplier<? extends ItemLike> item, int count, int emeralds) {
        offers.add(new MerchantOffer(new ItemCost(item.get(), count), new ItemStack(Items.EMERALD, emeralds), MAX_USES, 2, 0.05F));
    }
}
