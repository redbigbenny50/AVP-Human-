package com.human.common.registry.tag;

import com.human.HumanResources;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public class HumanEnchantmentTags {

    public static final TagKey<Enchantment> GUN_ENCHANTMENTS = create("gun_enchantments");

    /**
     * The list the gunEnchantmentControl game rule enforces: while ON, nothing in this tag can go on a gun and any
     * already on one is removed. Starts as Infinity and Mending; data packs can change it.
     */
    public static final TagKey<Enchantment> GUN_BLOCKED = create("gun_blocked");

    private static TagKey<Enchantment> create(String id) {
        return TagKey.create(Registries.ENCHANTMENT, HumanResources.location(id));
    }
}
