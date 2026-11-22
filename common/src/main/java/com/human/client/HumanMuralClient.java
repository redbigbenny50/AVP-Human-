package com.human.client;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerInfo;
import com.human.Human;
import com.human.common.registry.init.block.HumanMuralBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * The Panel Padding Mural page in JEI, REI and EMI ([stated] Oct 24: every new block ships with its recipe-viewer
 * support). The stonecutter recipes show in each viewer's own stonecutter tab. Murals are solid blocks drawn with plain
 * vanilla models, so they need no render layer.
 */
public final class HumanMuralClient {

    private HumanMuralClient() {}

    public static void initialize() {
        BLibViewers.registerInfo(
            new ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, "info/panel_padding_mural"),
                () -> HumanMuralBlocks.items().values().stream().map(holder -> new ItemStack(holder.get())).toList(),
                List.of(
                    Component.translatable("info.avp_human.panel_padding_mural.title").withStyle(ChatFormatting.BOLD),
                    Component.translatable("info.avp_human.panel_padding_mural.join"),
                    Component.translatable("info.avp_human.panel_padding_mural.tiling"),
                    Component.translatable("info.avp_human.panel_padding_mural.cutting")
                )
            )
        );
    }
}
