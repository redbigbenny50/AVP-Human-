package com.human.client.screen;

import com.human.Human;
import com.human.common.gameplay.geologist.GeologyTableBlockEntity;
import com.human.common.gameplay.geologist.GeologyTableMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * The Geology Table's screen, built to the APPROVED mockup ([stated] Nov 17, geology_table_screen_mockup.png): the
 * plain vanilla-grey screen of an unpowered machine, like the Industrial Furnace. The input slot with the job under it
 * (Assaying, Sieving or Cracking), an arrow that fills white as the job runs, and two rows of three output slots.
 * <p>
 * The texture is the mockup's own panel (176 x 166) with the white arrow beside it at 176,0. Every position here is the
 * mockup's: input 44,35, label centred on x 52 at y 56, arrow 68,39 (20 x 9), outputs from 98,26, "Inventory" at 8,73.
 * </p>
 */
public class GeologyTableScreen extends AbstractContainerScreen<GeologyTableMenu> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
        Human.MOD_ID,
        "textures/gui/container/geology_table.png"
    );

    private static final int ARROW_X = 68;

    private static final int ARROW_Y = 39;

    private static final int ARROW_WIDTH = 20;

    private static final int ARROW_HEIGHT = 9;

    private static final int LABEL = 0xFF404040;

    public GeologyTableScreen(GeologyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.inventoryLabelY = 73;
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);

        var filled = Math.round(menu.progress() * ARROW_WIDTH);
        if (filled > 0) {
            graphics.blit(TEXTURE, leftPos + ARROW_X, topPos + ARROW_Y, 176, 0, filled, ARROW_HEIGHT, 256, 256);
        }
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);

        var job = switch (menu.kind()) {
            case GeologyTableBlockEntity.KIND_ASSAY -> "assaying";
            case GeologyTableBlockEntity.KIND_SIEVE -> "sieving";
            case GeologyTableBlockEntity.KIND_CRACK -> "cracking";
            default -> null;
        };

        if (job != null) {
            var text = Component.translatable("gui.avp_human.geology_table." + job);
            graphics.drawString(font, text, 52 - font.width(text) / 2, 56, LABEL, false);
        }
    }
}
