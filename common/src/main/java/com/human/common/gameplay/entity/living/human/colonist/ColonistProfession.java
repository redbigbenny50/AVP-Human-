package com.human.common.gameplay.entity.living.human.colonist;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * A colonist's job; any mod can add one with {@link ColonistProfessions#register} during setup. The colonist handles
 * the rest: claiming a free workstation within 16 blocks, the outfit, trading, and losing the job when the station
 * breaks. A profession decides only its workstation, outfit, title and trades; per-colonist state goes in
 * {@link ColonistEntity#getProfessionData()}.
 */
public interface ColonistProfession {

    /** Saved on the colonist - never change it once released, or colonists in existing worlds lose the job. */
    ResourceLocation id();

    boolean isWorkstation(BlockState state);

    /** The trade screen's title, e.g. "Electrician". */
    Component title();

    /** Worn while the colonist holds the job - put on when it starts, taken off when it ends. Never dropped. */
    Map<EquipmentSlot, ItemStack> outfit();

    /** The colonist's trades. Called when the job starts and when the colonist's offers are rebuilt. */
    MerchantOffers createOffers(ColonistEntity colonist);

    /** A trade was made. Uses are already counted; override to keep your own tallies in the profession data. */
    default void onTrade(ColonistEntity colonist, MerchantOffer offer) {}

    /** How often, in ticks, the colonist restocks - while at its workstation. Vanilla villagers restock twice a day. */
    default int restockIntervalTicks() {
        return 12000;
    }
}
