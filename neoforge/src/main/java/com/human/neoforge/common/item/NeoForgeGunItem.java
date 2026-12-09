package com.human.neoforge.common.item;

import com.human.common.gameplay.item.GunItem;
import com.human.common.gameplay.item.gun.GunConfig;
import com.human.common.registry.tag.HumanEnchantmentTags;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.extensions.IItemExtension;
import org.jetbrains.annotations.NotNull;

public class NeoForgeGunItem extends GunItem implements IItemExtension {

    public NeoForgeGunItem(GunConfig gunConfig) {
        super(gunConfig);
    }

    @Override
    public boolean supportsEnchantment(@NotNull ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(HumanEnchantmentTags.GUN_ENCHANTMENTS) && !GunItem.isBlockedGunEnchantment(enchantment);
    }

    /**
     * The enchanting table offers only an enchantment's primary items, and guns are in no vanilla enchantable tag. Same
     * rule as the anvil, so guns enchant at the table and the anvil like any other weapon, as they do on Fabric.
     */
    @Override
    public boolean isPrimaryItemFor(@NotNull ItemStack stack, @NotNull Holder<Enchantment> enchantment) {
        return supportsEnchantment(stack, enchantment);
    }
}
