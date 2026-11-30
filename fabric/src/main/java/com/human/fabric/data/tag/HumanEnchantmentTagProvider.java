package com.human.fabric.data.tag;

import com.human.common.registry.tag.HumanEnchantmentTags;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.enchantment.Enchantments;

import java.util.concurrent.CompletableFuture;

public class HumanEnchantmentTagProvider extends FabricTagProvider.EnchantmentTagProvider {

    public HumanEnchantmentTagProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> completableFuture) {
        super(output, completableFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider wrapperLookup) {
        getOrCreateTagBuilder(HumanEnchantmentTags.GUN_ENCHANTMENTS)
            .add(
                Enchantments.FLAME,
                // [stated] Nov 26 - Infinity and Mending are gun enchantments again; the gunEnchantmentControl game
                // rule blocks them (see #avp_human:gun_blocked below) unless it is turned off.
                Enchantments.INFINITY,
                Enchantments.MENDING,
                Enchantments.MULTISHOT,
                Enchantments.PIERCING,
                Enchantments.POWER,
                Enchantments.PUNCH,
                Enchantments.QUICK_CHARGE,
                Enchantments.UNBREAKING,
                Enchantments.VANISHING_CURSE
            );

        // [stated] Nov 26 - the list the gunEnchantmentControl game rule enforces while ON. A data pack can extend it.
        getOrCreateTagBuilder(HumanEnchantmentTags.GUN_BLOCKED)
            .add(
                Enchantments.INFINITY,
                Enchantments.MENDING
            );
    }
}
