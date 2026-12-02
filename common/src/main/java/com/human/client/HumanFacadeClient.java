package com.human.client;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerInfo;
import com.human.Human;
import com.human.common.registry.init.HumanFacades;
import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Plastic facades on the client: the cutout layer (the frame has see-through gaps; BLib's generated facade model draws
 * in whichever layer the block is registered for, on both loaders) and the JEI / REI / EMI information page. [stated]
 * Oct 24: every new block ships with its recipe-viewer support. The stonecutter recipes themselves show in all three
 * viewers' own stonecutter tab.
 */
public final class HumanFacadeClient {

    private HumanFacadeClient() {}

    public static void initialize() {
        for (var block : HumanFacades.blockList()) {
            HumanClient.MOD.registries().registerBlockRenderLayer(block, RenderType.cutout());
        }

        BLibViewers.registerInfo(
            new ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, "info/plastic_facades"),
                () -> HumanFacades.items().values().stream().map(holder -> new ItemStack(holder.get())).toList(),
                List.of(
                    Component.translatable("info.avp_human.plastic_facades.title").withStyle(ChatFormatting.BOLD),
                    Component.translatable("info.avp_human.plastic_facades.cutting"),
                    Component.translatable("info.avp_human.plastic_facades.shapes"),
                    Component.translatable("info.avp_human.plastic_facades.placing"),
                    Component.translatable("info.avp_human.plastic_facades.upside_down"),
                    Component.translatable("info.avp_human.plastic_facades.disguise"),
                    Component.translatable("info.avp_human.plastic_facades.undisguise"),
                    Component.translatable("info.avp_human.plastic_facades.pipes"),
                    Component.translatable("info.avp_human.plastic_facades.pipes_break"),
                    Component.translatable("info.avp_human.plastic_facades.other_mods"),
                    Component.translatable("info.avp_human.plastic_facades.acid")
                )
            )
        );
    }
}
