package com.human.common.gameplay.entity.living.human.colonist;

import com.human.common.registry.init.HumanFabrication;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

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
}
