package com.human.client;

import com.blib.api.client.viewer.v1.BLibViewers;
import com.blib.api.client.viewer.v1.ViewerInfo;
import com.human.Human;
import com.human.common.registry.init.HumanHeads;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Nov 29 - the human head: its block and item renderers, and its recipe viewer page. */
public final class HumanHeadClient {

    private HumanHeadClient() {}

    public static void initialize() {
        HumanClient.MOD.registries()
            .registerBlockEntityRenderer(HumanHeads.BLOCK_ENTITY, com.human.client.render.block.HumanHeadRenderer::new);
        HumanClient.MOD.registries()
            .registerItemRenderer(HumanHeads.HUMAN_HEAD_ITEM, name -> com.human.client.render.item.HumanHeadItemRenderer::new);
        BLibViewers.registerInfo(
            new ViewerInfo(
                ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, "info/human_head"),
                () -> List.of(new ItemStack(HumanHeads.HUMAN_HEAD_ITEM.get())),
                List.of(
                    Component.translatable("info.avp_human.human_head.title").withStyle(ChatFormatting.BOLD),
                    Component.translatable("info.avp_human.human_head.drop"),
                    Component.translatable("info.avp_human.human_head.use")
                )
            )
        );
    }
}
