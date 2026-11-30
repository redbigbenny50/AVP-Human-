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
 * The Machinist, worked at the Machinist's Workbench. [stated] Nov 16: coveralls with the sleeves rolled, a tool belt
 * with a wrench and other tools, and a welding mask flipped up on his head. His hands are free - the tools are on the
 * belt (part of the coveralls' model).
 * <h2>TRADES</h2> [stated] Nov 16:
 * <ul>
 * <li>SELLS machine parts: copper coils, heat sinks, fans, an electric motor, a machine block.</li>
 * <li>SELLS two of the machine upgrade cards - speed, efficiency, hub, redstone - picked when he takes the job. Never
 * the turret cards.</li>
 * <li>BUYS steel, neodymium magnets, raw monazite, electric motors and machine blocks.</li>
 * <li>[stated] Nov 17 - SELLS Volume 3 of the manual for 10 emeralds, and, like every colonist, the W-Y faction license
 * as his last trade.</li>
 * </ul>
 * <h2>THE TWO CARDS</h2> Picked from the colonist's UUID, not at random, so they never change: the colonist re-asks its
 * profession for offers whenever its saved list is reconciled, and a random pick would add new cards each time. Without
 * a colonist (the recipe viewers' trade pages) all four are shown.
 */
public final class MachinistProfession implements ColonistProfession {

    public static final MachinistProfession INSTANCE = new MachinistProfession();

    private static final ResourceLocation ID = HumanResources.location("machinist");

    /** Trades before a restock - a vanilla villager's usual. */
    private static final int MAX_USES = 16;

    /** [stated] Nov 16 - each card is 28 emeralds. */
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

        // SELLS - machine parts.
        sell(offers, 6, HumanItems.COPPER_COIL, 4);
        sell(offers, 6, HumanItems.HEAT_SINK, 2);
        // [stated] Nov 26 - one servo now makes 4 fans (was 2): priced to match.
        sell(offers, 8, HumanItems.FAN, 4);
        sell(offers, 10, HumanItems.ELECTRIC_MOTOR, 1);
        // Nov 26 - a machine block now costs about 10% less to make (cheaper chips and fans).
        sell(offers, 18, HumanBlockItems.MACHINE_BLOCK, 1);
        sell(offers, 10, com.human.common.registry.init.HumanManuals.BUILDING_BETTER_WORLDS_3, 1);
        // [stated] Nov 20 - the furniture catalogues sell alongside Volume 3.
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
