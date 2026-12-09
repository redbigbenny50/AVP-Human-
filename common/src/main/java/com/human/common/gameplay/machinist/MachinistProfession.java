package com.human.common.gameplay.machinist;

import com.human.HumanResources;
import com.human.common.gameplay.entity.living.human.colonist.ColonistEntity;
import com.human.common.gameplay.entity.living.human.colonist.ColonistProfession;
import com.human.common.registry.init.HumanMachinist;
import com.human.common.registry.init.item.HumanBlockItems;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The Machinist, worked at the Machinist's Workbench. Sells machine parts, furniture catalogues, Volume 3 of the manual
 * and two of the four machine upgrade cards (never turret cards); buys steel, magnets, raw monazite, motors and
 * machine blocks; last trade is the W-Y faction license. The two cards come from the colonist's UUID so they never
 * change when offers are reconciled; the recipe viewers show all four.
 */
public final class MachinistProfession implements ColonistProfession {

    public static final MachinistProfession INSTANCE = new MachinistProfession();

    private static final ResourceLocation ID = HumanResources.location("machinist");

    /** Trades before a restock - a vanilla villager's usual. */
    private static final int MAX_USES = 16;

    /** Each card is 28 emeralds. */
    private static final int CARD_PRICE = 28;

    private MachinistProfession() {}

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean isWorkstation(BlockState state) {
        return state.is(HumanMachinist.WORKBENCH.get());
    }

    @Override
    public Component title() {
        return Component.translatable("entity.avp_human.colonist.machinist");
    }

    @Override
    public Map<EquipmentSlot, ItemStack> outfit() {
        return Map.of(
            EquipmentSlot.HEAD,
            new ItemStack(HumanMachinist.WELDING_MASK.get()),
            EquipmentSlot.CHEST,
            new ItemStack(HumanMachinist.COVERALLS.get()),
            EquipmentSlot.LEGS,
            new ItemStack(HumanMachinist.COVERALL_LEGS.get())
        );
    }

    @Override
    public MerchantOffers createOffers(ColonistEntity colonist) {
        var offers = new MerchantOffers();

        // Sells machine parts.
        sell(offers, 6, HumanItems.COPPER_COIL, 4);
        sell(offers, 6, HumanItems.HEAT_SINK, 2);
        // One servo makes 4 fans: priced to match.
        sell(offers, 8, HumanItems.FAN, 4);
        sell(offers, 10, HumanItems.ELECTRIC_MOTOR, 1);
        // Priced to the machine block's crafting cost.
        sell(offers, 18, HumanBlockItems.MACHINE_BLOCK, 1);
        sell(offers, 10, com.human.common.registry.init.HumanManuals.BUILDING_BETTER_WORLDS_3, 1);
        // The furniture catalogues sell alongside Volume 3.
        sell(offers, 8, com.human.common.registry.init.HumanManuals.FURNISHING_BETTER_WORLDS_1, 1);
        sell(offers, 8, com.human.common.registry.init.HumanManuals.FURNISHING_BETTER_WORLDS_2, 1);

        // ...and two machine upgrade cards.
        for (var card : cards(colonist)) {
            offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, CARD_PRICE), new ItemStack(card), MAX_USES, 10, 0.05F));
        }

        // BUYS.
        buy(offers, HumanItems.STEEL_INGOT, 8, 1);
        buy(offers, HumanItems.NEODYMIUM_MAGNET, 2, 1);
        buy(offers, HumanItems.RAW_MONAZITE, 4, 2);
        buy(offers, HumanItems.ELECTRIC_MOTOR, 1, 6);
        buy(offers, HumanBlockItems.MACHINE_BLOCK, 1, 11);

        com.human.common.gameplay.entity.living.human.colonist.ColonistTrades.addWyLicense(offers);

        return offers;
    }

    /** This colonist's two cards, from its UUID - or all four for the recipe viewers. */
    private static List<Item> cards(ColonistEntity colonist) {
        var all = List.of(
            HumanItems.SPEED_UPGRADE.get(),
            HumanItems.EFFICIENCY_UPGRADE.get(),
            (Item) HumanItems.HUB_UPGRADE.get(),
            HumanItems.REDSTONE_UPGRADE.get()
        );

        if (colonist == null) {
            return all;
        }

        var pool = new ArrayList<>(all);
        var seed = colonist.getUUID().getLeastSignificantBits() ^ colonist.getUUID().getMostSignificantBits();
        var first = pool.remove((int) Math.floorMod(seed, pool.size()));
        var second = pool.get((int) Math.floorMod(seed >>> 16, pool.size()));

        return List.of(first, second);
    }

    private static void sell(MerchantOffers offers, int emeralds, Supplier<? extends ItemLike> item, int count) {
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(item.get(), count), MAX_USES, 2, 0.05F));
    }

    private static void buy(MerchantOffers offers, Supplier<? extends ItemLike> item, int count, int emeralds) {
        offers.add(new MerchantOffer(new ItemCost(item.get(), count), new ItemStack(Items.EMERALD, emeralds), MAX_USES, 2, 0.05F));
    }
}
