package com.human.common.gameplay.entity.living.human.colonist;

import com.human.common.registry.init.HumanFabrication;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import org.jetbrains.annotations.Nullable;

/**
 * Trades every colonist profession shares. Each profession calls {@link #addWyLicense} last, so the W-Y faction license
 * is always the final trade. Colonists already in the world get it appended by {@code ColonistEntity.addMissingOffers};
 * saved trades are matched by what they sell and cost, so it never duplicates.
 */
public final class ColonistTrades {

    /** Trades before a restock - a vanilla villager's usual. */
    private static final int MAX_USES = 16;

    /** Price of the W-Y license. */
    private static final int LICENSE_DIAMONDS = 32;

    private ColonistTrades() {}

    /** The W-Y faction license, for 32 diamonds. Call last, so it is the final trade in the list. */
    public static void addWyLicense(MerchantOffers offers) {
        offers.add(
            new MerchantOffer(
                new ItemCost(Items.DIAMOND, LICENSE_DIAMONDS),
                new ItemStack(HumanFabrication.WY_FACTION_LICENSE.get()),
                MAX_USES,
                30,
                0.0F
            )
        );
    }

    /**
     * Called once per trade from {@code ColonistEntity.notifyTrade}: every cost paid in a filled container (a bucket of
     * anything) hands the empty container back - into the inventory, or at the player's feet when it is full.
     */
    public static void returnContainers(net.minecraft.world.entity.player.Player player, MerchantOffer offer) {
        giveBack(player, offer.getItemCostA());
        offer.getItemCostB().ifPresent(cost -> giveBack(player, cost));
    }

    private static void giveBack(net.minecraft.world.entity.player.Player player, ItemCost cost) {
        var container = emptyContainerOf(cost.item().value());

        if (container != null) {
            player.getInventory().placeItemBackInInventory(new ItemStack(container, cost.count()));
        }
    }

    /**
     * The empty container a filled one leaves, or null. Powder snow buckets have no crafting remainder in vanilla,
     * hence the second test.
     */
    private static @Nullable Item emptyContainerOf(Item item) {
        var remainder = item.getCraftingRemainingItem();

        if (remainder != null) {
            return remainder;
        }

        if (
            item != Items.BUCKET && (item instanceof net.minecraft.world.item.BucketItem
                || item instanceof net.minecraft.world.item.SolidBucketItem
                || item instanceof net.minecraft.world.item.MilkBucketItem)
        ) {
            return Items.BUCKET;
        }

        return null;
    }
}
