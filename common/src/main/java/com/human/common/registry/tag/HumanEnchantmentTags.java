package com.human.common.registry.tag;

import com.human.HumanResources;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.enchantment.Enchantment;

public class HumanEnchantmentTags {

    public static final TagKey<Enchantment> GUN_ENCHANTMENTS = create("gun_enchantments");

    /**
     * [stated] Nov 26 - the JSON list the gunEnchantmentControl game rule enforces: while the rule is ON, nothing in
     * this tag can go on a gun, and any already on one is taken off. Starts as Infinity and Mending; a data pack can
     * add to or replace it.
     */
    public static final TagKey<Enchantment> GUN_BLOCKED = create("gun_blocked");

    private static TagKey<Enchantment> create(String id) {
        return TagKey.create(Registries.ENCHANTMENT, HumanResources.location(id));
    }
}
