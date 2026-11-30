package com.human.fabric.data.lang.en_us.provider;

import com.human.common.registry.tag.HumanEnchantmentTags;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import java.util.function.Consumer;

public class EnUsEnchantmentTagProvider {

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        builder.add(HumanEnchantmentTags.GUN_ENCHANTMENTS, "Gun Enchantments");
        builder.add(HumanEnchantmentTags.GUN_BLOCKED, "Gun Blocked Enchantments");
        // [stated] Nov 26 - the gunEnchantmentControl game rule, which enforces that list.
        builder.add("gamerule.gunEnchantmentControl", "Gun Enchantment Control");
        builder.add(
            "gamerule.gunEnchantmentControl.description",
            "Guns refuse every enchantment on the gun_blocked list (Infinity and Mending by default). Off: guns take Infinity and Mending, but never both on one gun, like a bow."
        );
    };
}
