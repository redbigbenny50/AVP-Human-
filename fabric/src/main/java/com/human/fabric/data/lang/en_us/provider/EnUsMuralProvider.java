package com.human.fabric.data.lang.en_us.provider;

import com.human.common.registry.init.block.HumanMuralBlocks;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricLanguageProvider;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Names and the recipe-viewer information page for the Panel Padding Murals. */
public final class EnUsMuralProvider {

    public static final Consumer<FabricLanguageProvider.TranslationBuilder> CONSUMER = builder -> {
        HumanMuralBlocks.blocks().forEach((color, block) -> builder.add(block.get(), title(color.getName()) + " Panel Padding Mural"));

        builder.add("info.avp_human.panel_padding_mural.title", "Panel Padding Mural");
        builder.add(
            "info.avp_human.panel_padding_mural.join",
            "Place 9 of the same colour in a 3x3 and they join into one mural. It works on walls, floors and ceilings, and a block can be part of a wall mural and a floor mural at once."
        );
        builder.add(
            "info.avp_human.panel_padding_mural.tiling",
            "Bigger groups tile into repeating murals, counted in threes from the bottom corner. Blocks outside a complete 3x3 look like plain Panel Padding."
        );
        builder.add(
            "info.avp_human.panel_padding_mural.cutting",
            "Cut Panel Padding into a Panel Padding Mural of the same colour in a stonecutter, or a mural back into Panel Padding."
        );
    };

    private EnUsMuralProvider() {}

    /** light_blue -> Light Blue. */
    private static String title(String name) {
        return Arrays.stream(name.split("_"))
            .map(word -> word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1))
            .collect(Collectors.joining(" "));
    }
}
