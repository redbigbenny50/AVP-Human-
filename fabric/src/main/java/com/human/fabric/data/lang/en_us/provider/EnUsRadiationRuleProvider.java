package com.human.fabric.data.lang.en_us.provider;

import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import java.util.function.Consumer;

/** The radioactiveItems game rule's name and description, shown on the world's game rule screen. */
public final class EnUsRadiationRuleProvider {

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        builder.add("gamerule.radioactiveItems", "Radioactive Items");
        builder.add(
            "gamerule.radioactiveItems.description",
            "Radioactive items and blocks players place give off radiation. Off: they don't; natural ore, nuke fallout, trinitite from nukes and attacks still do."
        );
    };

    private EnUsRadiationRuleProvider() {}
}
