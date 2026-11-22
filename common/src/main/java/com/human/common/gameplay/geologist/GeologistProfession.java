package com.human.common.gameplay.geologist;

import com.human.HumanResources;
import com.human.common.gameplay.entity.living.human.colonist.ColonistEntity;
import com.human.common.gameplay.entity.living.human.colonist.ColonistProfession;
import com.human.common.gameplay.entity.living.human.colonist.ColonistTrades;
import com.human.common.registry.init.HumanGeologist;
import com.human.common.registry.init.HumanManuals;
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
 * The Geologist, worked at the Geology Table ([stated] Nov 17). He opens Volume 1, as the Electrician opens Volume 2
 * and the Machinist Volume 3. His outfit - "a miners coat with a hard hat with a light on it and some geology tools
 * strapped to him", as armour on the colonist, not a new model: a white hard hat with a headlamp, a slate-blue
 * knee-length coat with reflective bands, a rock hammer strapped to his back, sample pouches at both hips and a hand
 * lens on his chest, and canvas trousers with knee pads.
 * <h2>TRADES</h2>
 * <ul>
 * <li>SELLS Volume 1 of the manual, bundles of this mod's raw ores, and a geode.</li>
 * <li>BUYS coal, raw iron, raw copper, raw gold and amethyst shards in bulk.</li>
 * <li>[stated] Nov 17 - like every colonist, the W-Y faction license as his last trade.</li>
 * </ul>
 */
public final class GeologistProfession implements ColonistProfession {

    public static final GeologistProfession INSTANCE = new GeologistProfession();

    private static final ResourceLocation ID = HumanResources.location("geologist");

    /** Trades before a restock - a vanilla villager's usual. */
    private static final int MAX_USES = 16;

    private GeologistProfession() {}

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean isWorkstation(BlockState state) {
        return state.is(HumanGeologist.TABLE.get());
    }

    @Override
    public Component title() {
        return Component.translatable("entity.avp_human.colonist.geologist");
    }

    @Override
    public Map<EquipmentSlot, ItemStack> outfit() {
        return Map.of(
            EquipmentSlot.HEAD,
            new ItemStack(HumanGeologist.HARD_HAT.get()),
            EquipmentSlot.CHEST,
            new ItemStack(HumanGeologist.COAT.get()),
            EquipmentSlot.LEGS,
            new ItemStack(HumanGeologist.TROUSERS.get())
        );
    }

    @Override
    public MerchantOffers createOffers(ColonistEntity colonist) {
        var offers = new MerchantOffers();

        // SELLS - the first manual, this mod's ores, and a geode to crack.
        sell(offers, 6, HumanManuals.BUILDING_BETTER_WORLDS_1, 1);
        sell(offers, 4, HumanItems.RAW_BAUXITE, 8);
        sell(offers, 4, HumanItems.RAW_GALENA, 8);
        sell(offers, 4, HumanItems.RAW_ZINC, 8);
        sell(offers, 6, HumanItems.RAW_MONAZITE, 4);
        sell(offers, 8, HumanItems.RAW_TITANIUM, 4);
        sell(offers, 5, HumanGeologist.GEODE, 1);

        // BUYS - common finds in bulk.
        buy(offers, () -> Items.COAL, 16, 1);
        buy(offers, () -> Items.RAW_IRON, 8, 1);
        buy(offers, () -> Items.RAW_COPPER, 16, 1);
        buy(offers, () -> Items.RAW_GOLD, 4, 1);
        buy(offers, () -> Items.AMETHYST_SHARD, 8, 1);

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
