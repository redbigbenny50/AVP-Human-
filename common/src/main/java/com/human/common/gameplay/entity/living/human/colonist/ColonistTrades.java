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
 * Trades every colonist profession shares.
 * <p>
 * [stated] Nov 17 - "all of the colonists sell the wy license chip btw as one of their last trades". Each profession
 * calls {@link #addWyLicense} as the very last line of its offers, so the license is always at the bottom of the list.
 * The price is the electrician's from Oct 13: the W-Y faction license (every W-Y fabricator print) for 32 diamonds.
 * </p>
 * Colonists already in the world keep their saved order; {@code ColonistEntity.addMissingOffers} appends the license to
 * the end of their list the first time they are traded with, because a saved trade is matched by what it sells and what
 * it costs - so moving or adding this trade never duplicates it.
 */
public final class ColonistTrades {

    /** Trades before a restock - a vanilla villager's usual. */
    private static final int MAX_USES = 16;

    /** [stated] Oct 13 - 32 diamonds. */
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
     * [stated] Dec 3 - "anything traded in a bucket returns the bucket". Called once per trade from
     * {@code ColonistEntity.notifyTrade}: every cost paid in a filled container (a bucket of anything, by its crafting
     * remainder or by being a bucket item) hands the empty container back to the player - into the inventory, or at
     * their feet when it is full.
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
