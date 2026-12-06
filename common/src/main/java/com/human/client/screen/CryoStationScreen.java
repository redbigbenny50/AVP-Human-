package com.human.client.screen;

import com.human.HumanResources;
import com.human.client.screen.widget.GuiText;
import com.human.common.gameplay.cryotech.CryoStationJob;
import com.human.common.gameplay.cryotech.CryoStationMenu;
import com.human.common.gameplay.cryotech.FrostCoating;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;

/**
 * The Cryo Station's screen, built to the approved mockup ([stated] Dec 2: cryo_station_gui_mockup.png, "the
 * cryostation needs to have the muthur gui look and maybe have the 3 options as tabs. Also it should have a small
 * description saying what goes in the slot"). Every position below was measured off that mockup.
 * <ul>
 * <li>The vanilla frame and inventory, with a grey title row above a MUTHUR green panel (the Geneticist Station's
 * colours), and three tabs down the left of the frame like the Electronics Workstation's: Cryofluid, Cryogel and Frost
 * Coating.</li>
 * <li>In the panel: the tab's name at the top left and a status at the top right; a top and a bottom input joined by a
 * bracket and arrow to the output; a segmented progress bar, amber while working and green when done; and two lines
 * saying what goes in each slot.</li>
 * <li>An empty input shows a faint outline of what goes in it, and hovering it says so. On the Cryogel tab the bottom
 * slot is not used: it shows as an empty dark box.</li>
 * </ul>
 */
public class CryoStationScreen extends AbstractContainerScreen<CryoStationMenu> {

    private static final ResourceLocation TEXTURE = HumanResources.location("textures/gui/container/cryo_station.png");

    private static final int FRAME_X = CryoStationMenu.FRAME_X;

    private static final int FRAME_W = 176;

    private static final int FRAME_H = 166 + CryoStationMenu.TOP;

    // The panel.
    private static final int PANEL_LEFT = 7;

    private static final int PANEL_RIGHT = 169;

    private static final int PANEL_TOP = 16;

    private static final int PANEL_BOTTOM = 90;

    // The bracket, the arrow and the bar.
    private static final int BRACKET_X = 45;

    private static final int ARROW_END_X = 129;

    private static final int BAR_LEFT = 50;

    private static final int BAR_RIGHT = 126;

    private static final int BAR_TOP = 56;

    private static final int BAR_BOTTOM = 63;

    // The text.
    private static final int TEXT_X = 12;

    private static final int HEADER_Y = 20;

    private static final int STATUS_RIGHT = 166;

    private static final int LINE_1_Y = 69;

    private static final int LINE_2_Y = 78;

    // The tabs: down the left, beside the frame. The picked one runs into it.
    private static final int TAB_Y = 18;

    private static final int TAB_H = 26;

    private static final int TAB_STEP = 28;

    // The faint outlines of what goes in an empty slot, in the texture beside the frame (16 x 16 each).
    private static final int GHOST_U = 176;

    private static final int GHOST_SNOW = 0;

    private static final int GHOST_SLIME = 1;

    private static final int GHOST_WEAPON = 2;

    private static final int GHOST_GEL = 3;

    // Vanilla's panel greys.
    private static final int PANEL = 0xFFC6C6C6;

    private static final int PANEL_DARK = 0xFFAAAAAA;

    private static final int LIGHT = 0xFFFFFFFF;

    private static final int LIGHT_DARK = 0xFFD8D8D8;

    private static final int SHADOW = 0xFF555555;

    // The MUTHUR screen's colours (the blueprint table's and the Geneticist Station's).
    private static final int SCREEN = 0xFF09180F;

    private static final int WELL = 0xFF0F2618;

    private static final int EDGE = 0xFF1A4429;

    private static final int MINT = 0xFF6EF68D;

    private static final int MID = 0xFF33974F;

    private static final int DIM = 0xFF23573A;

    private static final int AMBER = 0xFFF0BE3C;

    private static final int TITLE = 0xFF404040;

    private ItemStack[] tabIcons;

    public CryoStationScreen(CryoStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = FRAME_X + FRAME_W;
        imageHeight = FRAME_H;
        titleLabelX = FRAME_X + 8;
        titleLabelY = 6;
        // The approved mockup has no "Inventory" label, like the Geneticist Station - park it off screen.
        inventoryLabelY = 99999;
    }

    private ItemStack[] tabIcons() {
        if (tabIcons == null) {
            tabIcons = new ItemStack[] {
                new ItemStack(Items.POWDER_SNOW_BUCKET),
                new ItemStack(Items.SLIME_BALL),
                FrostCoating.coat(new ItemStack(Items.IRON_SWORD))
            };
        }
        return tabIcons;
    }

    private int frameLeft() {
        return leftPos + FRAME_X;
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        var left = frameLeft();
        var top = topPos;
        var job = menu.job();

        graphics.blit(TEXTURE, left, top, 0, 0, FRAME_W, FRAME_H, 256, 256);
        renderTabs(graphics, job);

        // The green screen, mint-edged.
        graphics.fill(left + PANEL_LEFT, top + PANEL_TOP, left + PANEL_RIGHT, top + PANEL_BOTTOM, MINT);
        graphics.fill(left + PANEL_LEFT + 1, top + PANEL_TOP + 1, left + PANEL_RIGHT - 1, top + PANEL_BOTTOM - 1, SCREEN);

        // The wells.
        well(graphics, CryoStationMenu.TOP_X, CryoStationMenu.TOP_Y);

        if (job.bottomUsed()) {
            well(graphics, CryoStationMenu.BOTTOM_X, CryoStationMenu.BOTTOM_Y);
        } else {
            var x = left + CryoStationMenu.BOTTOM_X;
            var y = top + CryoStationMenu.BOTTOM_Y;
            graphics.fill(x - 1, y - 1, x + 17, y + 17, EDGE);
            graphics.fill(x, y, x + 16, y + 16, SCREEN);
        }

        well(graphics, CryoStationMenu.OUTPUT_X, CryoStationMenu.OUTPUT_Y);

        // Faint outlines of what goes in an EMPTY input.
        if (menu.top().isEmpty()) {
            var ghost = switch (job) {
                case CRYOFLUID -> GHOST_SNOW;
                case CRYOGEL -> GHOST_SLIME;
                case FROST_COATING -> GHOST_WEAPON;
            };
            graphics.blit(TEXTURE, left + CryoStationMenu.TOP_X, top + CryoStationMenu.TOP_Y, GHOST_U, ghost * 16, 16, 16, 256, 256);
        }

        if (job.bottomUsed() && menu.bottom().isEmpty()) {
            graphics.blit(
                TEXTURE,
                left + CryoStationMenu.BOTTOM_X,
                top + CryoStationMenu.BOTTOM_Y,
                GHOST_U,
                GHOST_GEL * 16,
                16,
                16,
                256,
                256
            );
        }

        var status = menu.status();
        var done = status == CryoStationMenu.Status.DONE;
        var line = done ? MINT : MID;

        // The bracket from the inputs, and the arrow to the output.
        var topMid = top + CryoStationMenu.TOP_Y + 8;
        var bottomMid = top + CryoStationMenu.BOTTOM_Y + 8;
        var arrowY = top + CryoStationMenu.OUTPUT_Y + 8;
        var bracket = left + BRACKET_X;

        graphics.fill(left + 43, topMid, bracket + 1, topMid + 1, MID);

        if (job.bottomUsed()) {
            graphics.fill(left + 43, bottomMid, bracket + 1, bottomMid + 1, MID);
        }

        var bracketBottom = Math.max(arrowY, job.bottomUsed() ? bottomMid : topMid);
        graphics.fill(bracket, topMid, bracket + 1, bracketBottom + 1, MID);
        graphics.fill(bracket, arrowY, left + ARROW_END_X + 1, arrowY + 1, line);

        for (var step = 1; step <= 2; step++) {
            graphics.fill(left + ARROW_END_X - step, arrowY - step, left + ARROW_END_X - step + 1, arrowY - step + 1, line);
            graphics.fill(left + ARROW_END_X - step, arrowY + step, left + ARROW_END_X - step + 1, arrowY + step + 1, line);
        }

        // The bar: a dim frame, segmented fill - a 1 px gap every 5 px, amber while working, green when done.
        graphics.renderOutline(left + BAR_LEFT, top + BAR_TOP, BAR_RIGHT - BAR_LEFT + 1, BAR_BOTTOM - BAR_TOP + 1, DIM);
        var fraction = done ? 1.0F : status == CryoStationMenu.Status.WORKING ? menu.progress() / (float) job.ticks() : 0.0F;
        var inner = BAR_RIGHT - BAR_LEFT - 3;
        var filled = (int) (inner * fraction);
        var colour = done ? MINT : AMBER;

        for (int i = 0; i < filled; i++) {
            if ((i + 1) % 5 == 0) {
                continue;
            }
            var x = left + BAR_LEFT + 2 + i;
            graphics.fill(x, top + BAR_TOP + 2, x + 1, top + BAR_BOTTOM - 1, colour);
        }
    }

    /** The MUTHUR slot well: dark edge top and left, mint bottom and right, dark green inside. */
    private void well(GuiGraphics graphics, int x, int y) {
        var left = frameLeft() + x;
        var top = topPos + y;
        graphics.fill(left - 1, top - 1, left + 17, top + 17, EDGE);
        graphics.fill(left, top, left + 17, top + 17, MINT);
        graphics.fill(left, top, left + 16, top + 16, WELL);
    }

    private void renderTabs(GuiGraphics graphics, CryoStationJob job) {
        var left = leftPos;
        var frame = frameLeft();
        var icons = tabIcons();

        for (var index = 0; index < icons.length; index++) {
            var top = tabTop(index);

            if (index == job.ordinal()) {
                graphics.fill(left, top, frame, top + TAB_H, 0xFF000000);
                graphics.fill(left + 1, top + 1, frame + 3, top + TAB_H - 1, PANEL);
                graphics.fill(left + 1, top + 1, frame + 3, top + 3, LIGHT);
                graphics.fill(left + 1, top + 1, left + 3, top + TAB_H - 1, LIGHT);
                graphics.fill(left + 3, top + TAB_H - 3, frame + 3, top + TAB_H - 1, SHADOW);
                graphics.renderItem(icons[index], left + 6, top + 5);
            } else {
                graphics.fill(left + 2, top, frame, top + TAB_H, 0xFF000000);
                graphics.fill(left + 3, top + 1, frame, top + TAB_H - 1, PANEL_DARK);
                graphics.fill(left + 3, top + 1, frame, top + 2, LIGHT_DARK);
                graphics.fill(left + 3, top + 1, left + 4, top + TAB_H - 1, LIGHT_DARK);
                graphics.fill(left + 4, top + TAB_H - 2, frame, top + TAB_H - 1, SHADOW);
                graphics.renderItem(icons[index], left + 7, top + 5);
            }
        }
    }

    private int tabTop(int index) {
        return topPos + TAB_Y + index * TAB_STEP;
    }

    /** The tab under the mouse, or -1. */
    private int tabAt(double mouseX, double mouseY) {
        for (var index = 0; index < CryoStationJob.values().length; index++) {
            var top = tabTop(index);

            if (mouseX >= leftPos && mouseX < frameLeft() && mouseY >= top && mouseY < top + TAB_H) {
                return index;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        var clicked = tabAt(mouseX, mouseY);

        if (clicked >= 0) {
            if (
                clicked != menu.job().ordinal() && minecraft != null && minecraft.player != null && minecraft.gameMode != null
                    && menu.clickMenuButton(minecraft.player, clicked)
            ) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, clicked);
            }
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TITLE, false);

        graphics.pose().pushPose();
        graphics.pose().translate(FRAME_X, 0.0F, 0.0F);

        var job = menu.job();
        var key = "gui.avp_human.cryo_station." + job.id();

        graphics.drawString(font, Component.translatable("gui.avp_human.cryo_station.tab." + job.id()), TEXT_X, HEADER_Y, MINT, false);

        var status = statusLine(job, menu.status());
        graphics.drawString(font, status.text(), STATUS_RIGHT - font.width(status.text()), HEADER_Y, status.colour(), false);

        graphics.drawString(font, Component.translatable(key + ".line1"), TEXT_X, LINE_1_Y, MINT, false);
        graphics.drawString(font, Component.translatable(key + ".line2"), TEXT_X, LINE_2_Y, job.bottomUsed() ? MID : DIM, false);

        graphics.pose().popPose();
    }

    private record Line(
        Component text,
        int colour
    ) {}

    private static Line statusLine(CryoStationJob job, CryoStationMenu.Status status) {
        return switch (status) {
            case WORKING -> new Line(Component.translatable("gui.avp_human.cryo_station.working"), AMBER);
            case DONE -> new Line(Component.translatable("gui.avp_human.cryo_station.done"), MINT);
            case NEEDS_GEL -> new Line(Component.translatable("gui.avp_human.cryo_station.add_gel"), AMBER);
            case OUTPUT_FULL -> new Line(Component.translatable("gui.avp_human.cryo_station.output_full"), AMBER);
            case WRONG_TAB -> new Line(Component.translatable("gui.avp_human.cryo_station.wrong_tab"), AMBER);
            case NEEDS_TOP -> new Line(Component.translatable("gui.avp_human.cryo_station." + job.id() + ".add"), AMBER);
            case EMPTY -> new Line(Component.translatable("gui.avp_human.cryo_station." + job.id() + ".add"), DIM);
        };
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);

        var tab = tabAt(mouseX, mouseY);

        if (tab >= 0) {
            GuiText.tooltip(
                graphics,
                font,
                Component.translatable("gui.avp_human.cryo_station.tab." + CryoStationJob.byIndex(tab).id()),
                mouseX,
                mouseY
            );
            return;
        }

        // Hovering an EMPTY input says what goes in it.
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty()) {
            var job = menu.job();
            var key = "gui.avp_human.cryo_station." + job.id();

            if (hoveredSlot.index == CryoStationMenu.TOP_SLOT) {
                GuiText.tooltip(graphics, font, Component.translatable(key + ".hint.top"), mouseX, mouseY);
            } else if (hoveredSlot.index == CryoStationMenu.BOTTOM_SLOT && job.bottomUsed()) {
                GuiText.tooltip(graphics, font, Component.translatable(key + ".hint.bottom"), mouseX, mouseY);
            }
        }
    }
}
