package com.human.client.screen;

import com.human.common.gameplay.aquarium.AquariumMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * Nov 2 - the aquarium screen, drawn to the approved mockup (aquarium_gui_mockup.png): 176 x 229, the decorations table
 * (8 x 3) at 8,28 and the fish table (8 x 2) at 8,96, each with a scrollbar at x 154, the inventory at 7,146. All text
 * is the standard font and size, inside its frame. Slots past a small tank's capacity are dimmed.
 */
public class AquariumScreen extends AbstractContainerScreen<AquariumMenu> {

    private static final ResourceLocation TEXTURE = com.human.HumanResources.location("textures/gui/aquarium.png");

    private static final ResourceLocation SCROLLER = ResourceLocation.withDefaultNamespace("container/creative_inventory/scroller");

    private static final ResourceLocation SCROLLER_OFF = ResourceLocation.withDefaultNamespace(
        "container/creative_inventory/scroller_disabled"
    );

    private static final int TEXT = 0x404040;

    private static final int TRACK_X = 154, DECOR_Y = 28, DECOR_H = 54, FISH_Y = 96, FISH_H = 36;

    private int dragging = -1; // 0 decorations, 1 fish

    public AquariumScreen(AquariumMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 229;
        inventoryLabelY = 136;
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        dimPastCapacity(graphics, menu.decorCapacity(), menu.decorScroll(), AquariumMenu.DECOR_ROWS, DECOR_Y);
        dimPastCapacity(graphics, menu.fishCapacity(), menu.fishScroll(), AquariumMenu.FISH_ROWS, FISH_Y);
        scroller(graphics, DECOR_Y, DECOR_H, menu.decorScroll(), AquariumMenu.maxScroll(menu.decorCapacity(), AquariumMenu.DECOR_ROWS));
        scroller(graphics, FISH_Y, FISH_H, menu.fishScroll(), AquariumMenu.maxScroll(menu.fishCapacity(), AquariumMenu.FISH_ROWS));
    }

    private void dimPastCapacity(GuiGraphics graphics, int capacity, int scroll, int rows, int y0) {
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < AquariumMenu.COLUMNS; c++) {
                if ((scroll + r) * AquariumMenu.COLUMNS + c >= capacity) {
                    int x = leftPos + 9 + c * 18, y = topPos + y0 + 1 + r * 18;
                    graphics.fill(x, y, x + 16, y + 16, 0xA0373737);
                }
            }
        }
    }

    private void scroller(GuiGraphics graphics, int y, int h, int scroll, int max) {
        int travel = h - 2 - 15;
        int offset = max > 0 ? Math.round(travel * (scroll / (float) max)) : 0;
        graphics.blitSprite(max > 0 ? SCROLLER : SCROLLER_OFF, leftPos + TRACK_X + 1, topPos + y + 1 + offset, 12, 15);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(
            font,
            Component.translatable("container.avp_human.aquarium", menu.sizeX(), menu.sizeZ(), menu.sizeY()),
            8,
            6,
            TEXT,
            false
        );
        graphics.drawString(font, Component.translatable("container.avp_human.aquarium.decorations"), 8, 18, TEXT, false);
        right(graphics, menu.decorCount() + "/" + menu.decorCapacity(), 18);
        graphics.drawString(font, Component.translatable("container.avp_human.aquarium.fish"), 8, 86, TEXT, false);
        right(graphics, menu.fishCount() + "/" + menu.fishCapacity(), 86);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT, false);
    }

    private void right(GuiGraphics graphics, String text, int y) {
        graphics.drawString(font, text, 152 - font.width(text), y, TEXT, false);
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    // ---- scrolling: the mouse wheel over a table, or dragging its scroller

    private int tableAt(double mouseX, double mouseY) {
        double x = mouseX - leftPos, y = mouseY - topPos;
        if (x >= 8 && x < TRACK_X + 14 && y >= DECOR_Y && y < DECOR_Y + DECOR_H)
            return 0;
        if (x >= 8 && x < TRACK_X + 14 && y >= FISH_Y && y < FISH_Y + FISH_H)
            return 1;
        return -1;
    }

    private void send(int id) {
        if (menu.clickMenuButton(minecraft.player, id) && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int table = tableAt(mouseX, mouseY);
        if (table >= 0 && scrollY != 0) {
            send(table * 2 + (scrollY > 0 ? 0 : 1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = mouseX - leftPos, y = mouseY - topPos;
        if (button == 0 && x >= TRACK_X && x < TRACK_X + 14) {
            if (y >= DECOR_Y && y < DECOR_Y + DECOR_H) {
                dragging = 0;
                dragTo(mouseY);
                return true;
            }
            if (y >= FISH_Y && y < FISH_Y + FISH_H) {
                dragging = 1;
                dragTo(mouseY);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging >= 0) {
            dragTo(mouseY);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    private void dragTo(double mouseY) {
        boolean fish = dragging == 1;
        int y0 = fish ? FISH_Y : DECOR_Y, h = fish ? FISH_H : DECOR_H;
        int max = fish
            ? AquariumMenu.maxScroll(menu.fishCapacity(), AquariumMenu.FISH_ROWS)
            : AquariumMenu.maxScroll(menu.decorCapacity(), AquariumMenu.DECOR_ROWS);
        if (max <= 0)
            return;
        float t = (float) ((mouseY - topPos - y0 - 1 - 7.5) / (h - 2 - 15));
        int row = Math.max(0, Math.min(max, Math.round(t * max)));
        if (row != (fish ? menu.fishScroll() : menu.decorScroll())) {
            send((fish ? 2000 : 1000) + row);
        }
    }
}
