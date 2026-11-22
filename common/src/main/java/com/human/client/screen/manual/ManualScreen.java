/*
 * Ported from avp_alien's FieldManualScreen (itself the dropship_transport manual) for the "Building Better Worlds"
 * series. The panel, index rail, scrolling, page buttons and every element type keep the SAME pixel layout, so a page
 * authored for the field manual renders here unchanged and the approved page mockups match the game exactly. Nov 12
 * additions, all driven from the JSON with no per-volume code: - "process": input slot -> machine icon -> output slot
 * (smelting, blasting, grinding, pressing cards). - "table": rows of text under a highlighted header row, with fixed
 * column widths. - "item" children inside a "row": a bare item icon with its tooltip. - "required_mod" on ANY element,
 * not just sections and pages, so single lines (the acid notes) can hide. - item ids may carry a count,
 * "avp_human:titanium_dust*2", drawn with the normal stack-count decoration. Nov 17 addition ([stated]
 * "a clay block with an arrow showing 4 clay balls. so it only takes up one line"): - "pairs": one-line recipes,
 * "input -> output" cells, {@code columns} to a line (3 by default), 18px a line.
 */
package com.human.client.screen.manual;

import com.google.gson.Gson;
import com.human.Human;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class ManualScreen extends Screen {

    private static final Gson GSON = new Gson();

    private static final int PANEL_WIDTH = 350;

    private static final int PANEL_HEIGHT = 210;

    private static final int BACKGROUND = 0xF0D8D2C2;

    private static final int BORDER = 0xFF2B2B2B;

    private static final int TITLE = 0xFF1B1B1B;

    private static final int HEADER = 0xFF167A55;

    private static final int TEXT = 0xFF303030;

    private static final int MUTED_TEXT = 0xFF5D5D5D;

    private static final int IMAGE_BORDER = 0xFF565656;

    private static final int IMAGE_FILL = 0x40202020;

    /** [stated] Nov 13 - a link to another page of the same book: underlined, lighter while hovered. */
    private static final int LINK = 0xFF1F5FA6;

    private static final int LINK_HOVER = 0xFF4A8BD6;

    /** A clickable link drawn this frame: its box on screen and the "Section/Page" it opens. */
    private record LinkHit(
        int x0,
        int y0,
        int x1,
        int y1,
        String target
    ) {}

    /** Links drawn this frame, rebuilt every render; only the parts inside the page viewport count. */
    private final List<LinkHit> linkHits = new ArrayList<>();

    private int viewportTop;

    private int viewportBottom;

    /** A process card is one row: slot, arrow, machine icon, arrow, slot. */
    private static final int PROCESS_WIDTH = 18 + 4 + 8 + 2 + 16 + 2 + 8 + 4 + 18;

    private final ResourceLocation manualJson;

    private List<ManualSection> sections = List.of();

    private int sectionIndex;

    private int pageIndex;

    private ItemStack hoveredItem = ItemStack.EMPTY;

    private int scrollAmount;

    private int contentHeight;

    private int maxScroll;

    /**
     * [stated] Nov 13 - the index rail scrolls: books are split into chapters where it makes sense, never squeezed to
     * fit the panel. Nine 16px buttons at 18px steps fill the rail between y+18 and the divider's end at y+180; a book
     * with more sections shows nine at a time beside a thin scroll bar, and one with nine or fewer looks as it always
     * did.
     */
    private static final int RAIL_ROWS = 9;

    private static final int RAIL_TOP = 18;

    private static final int RAIL_STEP = 18;

    private static final int RAIL_WIDTH = 128;

    /** Button width when the rail scrolls, leaving room for the bar inside the divider. */
    private static final int RAIL_WIDTH_SCROLLING = 122;

    /** First section shown on the rail. */
    private int railScroll;

    public ManualScreen(ResourceLocation manualJson, Component title) {
        super(title);
        this.manualJson = manualJson;
    }

    @Override
    protected void init() {
        this.sections = loadManualSections(this.manualJson);
        this.sectionIndex = clamp(this.sectionIndex, 0, this.sections.size() - 1);
        this.pageIndex = clamp(this.pageIndex, 0, currentSection().pages().size() - 1);
        rebuildManualWidgets();
    }

    private void rebuildManualWidgets() {
        clearWidgets();
        int x = (this.width - PANEL_WIDTH) / 2;
        int y = (this.height - PANEL_HEIGHT) / 2;
        int buttonY = y + PANEL_HEIGHT - 25;
        addRenderableWidget(Button.builder(Component.literal("<<"), button -> previousSection()).bounds(x + 8, buttonY, 28, 18).build());
        addRenderableWidget(Button.builder(Component.literal("<"), button -> previousPage()).bounds(x + 42, buttonY, 24, 18).build());
        addRenderableWidget(
            Button.builder(Component.literal(">"), button -> nextPage()).bounds(x + PANEL_WIDTH - 66, buttonY, 24, 18).build()
        );
        addRenderableWidget(
            Button.builder(Component.literal(">>"), button -> nextSection()).bounds(x + PANEL_WIDTH - 36, buttonY, 28, 18).build()
        );

        int indexX = x + 8;
        int indexY = y + RAIL_TOP;
        int indexWidth = railScrolls() ? RAIL_WIDTH_SCROLLING : RAIL_WIDTH;
        this.railScroll = clamp(this.railScroll, 0, maxRailScroll());
        int last = Math.min(this.sections.size(), this.railScroll + RAIL_ROWS);
        for (int i = this.railScroll; i < last; i++) {
            int target = i;
            ManualSection section = this.sections.get(i);
            addRenderableWidget(
                Button.builder(Component.literal(section.title()), button -> setSection(target))
                    .bounds(indexX, indexY + (i - this.railScroll) * RAIL_STEP, indexWidth, 16)
                    .build()
            );
        }
    }

    private boolean railScrolls() {
        return this.sections.size() > RAIL_ROWS;
    }

    private int maxRailScroll() {
        return Math.max(0, this.sections.size() - RAIL_ROWS);
    }

    /** Scrolls the rail so the open section is on it (after << and >>, which can wrap past the end). */
    private void keepSectionOnRail() {
        if (this.sectionIndex < this.railScroll) {
            this.railScroll = this.sectionIndex;
        } else if (this.sectionIndex >= this.railScroll + RAIL_ROWS) {
            this.railScroll = this.sectionIndex - RAIL_ROWS + 1;
        }
        this.railScroll = clamp(this.railScroll, 0, maxRailScroll());
    }

    private void setRailScroll(int row) {
        int clamped = clamp(row, 0, maxRailScroll());
        if (clamped != this.railScroll) {
            this.railScroll = clamped;
            rebuildManualWidgets();
        }
    }

    /** The rail's bar: same colours as the page scroll bar, just inside the divider. */
    private void drawRailScrollbar(GuiGraphics graphics, int x, int y) {
        if (!railScrolls()) {
            return;
        }
        int barX = x + 8 + RAIL_WIDTH_SCROLLING + 3;
        int top = y + RAIL_TOP;
        int bottom = top + RAIL_ROWS * RAIL_STEP - 2;
        int trackHeight = bottom - top;
        graphics.fill(barX, top, barX + 3, bottom, 0x40303030);
        int thumbHeight = clamp(trackHeight * RAIL_ROWS / this.sections.size(), 12, trackHeight);
        int travel = Math.max(1, trackHeight - thumbHeight);
        int thumbY = top + (int) ((this.railScroll / (double) Math.max(1, maxRailScroll())) * travel);
        graphics.fill(barX, thumbY, barX + 3, thumbY + thumbHeight, 0x66303030);
    }

    private boolean overRail(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x + 8 && mouseX < x + 146 && mouseY >= y + RAIL_TOP && mouseY < y + RAIL_TOP + RAIL_ROWS * RAIL_STEP;
    }

    @Override
    public void renderBackground(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Intentionally no-op: the manual draws its own panel and must not use the blurred screen background.
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = (this.width - PANEL_WIDTH) / 2;
        int y = (this.height - PANEL_HEIGHT) / 2;
        graphics.fill(x, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, BACKGROUND);
        graphics.fill(x, y, x + PANEL_WIDTH, y + 2, BORDER);
        graphics.fill(x, y + PANEL_HEIGHT - 2, x + PANEL_WIDTH, y + PANEL_HEIGHT, BORDER);
        graphics.fill(x, y, x + 2, y + PANEL_HEIGHT, BORDER);
        graphics.fill(x + PANEL_WIDTH - 2, y, x + PANEL_WIDTH, y + PANEL_HEIGHT, BORDER);
        graphics.fill(x + 146, y + 12, x + 148, y + PANEL_HEIGHT - 30, 0x66303030);

        ManualSection section = currentSection();
        ManualPage page = currentPage();
        graphics.drawString(this.font, Component.literal(page.title()), x + 160, y + 14, TITLE, false);

        int contentX = x + 160;
        int contentY = y + 30;
        int contentWidth = PANEL_WIDTH - 182;
        int maxY = y + PANEL_HEIGHT - 33;
        int viewportHeight = Math.max(1, maxY - contentY);
        this.hoveredItem = ItemStack.EMPTY;
        this.maxScroll = Math.max(0, this.contentHeight - viewportHeight);
        this.scrollAmount = clamp(this.scrollAmount, 0, this.maxScroll);

        boolean mouseInsideContent = mouseX >= contentX && mouseX < contentX + contentWidth && mouseY >= contentY && mouseY < maxY;
        int renderMouseX = mouseInsideContent ? mouseX : Integer.MIN_VALUE;
        int renderMouseY = mouseInsideContent ? mouseY : Integer.MIN_VALUE;

        this.linkHits.clear();
        this.viewportTop = contentY;
        this.viewportBottom = maxY;
        graphics.enableScissor(contentX, contentY, contentX + contentWidth, maxY);
        int renderedEndY = drawPageElements(
            graphics,
            page.elements(),
            contentX,
            contentY - this.scrollAmount,
            contentWidth,
            contentY - this.scrollAmount + 10000,
            renderMouseX,
            renderMouseY
        );
        graphics.disableScissor();

        this.contentHeight = Math.max(0, renderedEndY - (contentY - this.scrollAmount));
        this.maxScroll = Math.max(0, this.contentHeight - viewportHeight);
        this.scrollAmount = clamp(this.scrollAmount, 0, this.maxScroll);
        drawContentScrollbar(graphics, contentX + contentWidth + 3, contentY, maxY, viewportHeight);
        drawRailScrollbar(graphics, x, y);

        String count = (this.pageIndex + 1) + " / " + section.pages().size();
        graphics.drawString(
            this.font,
            Component.literal(count),
            x + PANEL_WIDTH / 2 - this.font.width(count) / 2,
            y + PANEL_HEIGHT - 21,
            TEXT,
            false
        );

        super.render(graphics, mouseX, mouseY, partialTick);

        if (!this.hoveredItem.isEmpty()) {
            graphics.renderTooltip(this.font, this.hoveredItem, mouseX, mouseY);
        }
    }

    private void drawContentScrollbar(GuiGraphics graphics, int x, int y, int maxY, int viewportHeight) {
        if (this.maxScroll <= 0) {
            return;
        }
        int trackHeight = Math.max(1, maxY - y);
        graphics.fill(x, y, x + 3, maxY, 0x40303030);
        int thumbHeight = clamp((viewportHeight * trackHeight) / Math.max(viewportHeight, this.contentHeight), 12, trackHeight);
        int travel = Math.max(1, trackHeight - thumbHeight);
        int thumbY = y + (int) ((this.scrollAmount / (double) Math.max(1, this.maxScroll)) * travel);
        graphics.fill(x, thumbY, x + 3, thumbY + thumbHeight, 0x66303030);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int x = (this.width - PANEL_WIDTH) / 2;
        int y = (this.height - PANEL_HEIGHT) / 2;
        int contentX = x + 160;
        int contentY = y + 30;
        int contentWidth = PANEL_WIDTH - 182;
        int maxY = y + PANEL_HEIGHT - 33;
        if (mouseX >= contentX && mouseX < contentX + contentWidth + 8 && mouseY >= contentY && mouseY < maxY && this.maxScroll > 0) {
            this.scrollAmount = clamp(this.scrollAmount - (int) Math.round(scrollY * 16.0D), 0, this.maxScroll);
            return true;
        }
        if (railScrolls() && overRail(mouseX, mouseY, x, y) && scrollY != 0) {
            setRailScroll(this.railScroll - (int) Math.signum(scrollY));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = (this.width - PANEL_WIDTH) / 2;
        int y = (this.height - PANEL_HEIGHT) / 2;
        int barX = x + 8 + RAIL_WIDTH_SCROLLING + 3;
        int top = y + RAIL_TOP;
        int bottom = top + RAIL_ROWS * RAIL_STEP - 2;
        // A link on the page: only where it shows inside the page viewport.
        if (button == 0 && mouseY >= this.viewportTop && mouseY < this.viewportBottom) {
            for (LinkHit hit : this.linkHits) {
                if (mouseX >= hit.x0() && mouseX < hit.x1() && mouseY >= hit.y0() && mouseY < hit.y1() && openTarget(hit.target())) {
                    Minecraft.getInstance()
                        .getSoundManager()
                        .play(
                            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN,
                                1.0F
                            )
                        );
                    return true;
                }
            }
        }
        // A click on the rail's bar jumps the rail to that point.
        if (button == 0 && railScrolls() && mouseX >= barX - 1 && mouseX < barX + 4 && mouseY >= top && mouseY < bottom) {
            setRailScroll((int) Math.round((mouseY - top) / (double) (bottom - top) * maxRailScroll()));
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Elements
    // ------------------------------------------------------------------------------------------------------------

    private int drawPageElements(
        GuiGraphics graphics,
        List<ManualElement> elements,
        int x,
        int y,
        int width,
        int maxY,
        int mouseX,
        int mouseY
    ) {
        int cursorY = y;
        for (ManualElement element : elements) {
            if (element == null || cursorY > maxY) {
                continue;
            }
            String type = element.type().toLowerCase(Locale.ROOT);
            switch (type) {
                case "header" -> {
                    cursorY = drawWrappedText(graphics, element.text(), x, cursorY, width, maxY, HEADER);
                    cursorY += element.spacingAfter();
                }
                case "bullet" -> {
                    graphics.drawString(this.font, Component.literal("\u2022"), x, cursorY, TEXT, false);
                    cursorY = drawWrappedText(graphics, element.text(), x + 9, cursorY, width - 9, maxY, TEXT);
                    cursorY += element.spacingAfter();
                }
                case "image" -> {
                    int imageWidth = clamp(element.width(), 16, width);
                    int imageHeight = clamp(element.height(), 16, Math.max(16, maxY - cursorY));
                    int imageX = x + Math.max(0, (width - imageWidth) / 2);
                    if (cursorY + imageHeight > maxY) {
                        graphics.drawString(this.font, Component.literal("..."), x, cursorY, TEXT, false);
                        return maxY + 1;
                    }
                    drawManualImage(graphics, imageX, cursorY, imageWidth, imageHeight, element);
                    cursorY += imageHeight + element.spacingAfter();
                }
                case "cycle_image" -> {
                    int imageWidth = clamp(element.width(), 16, width);
                    int imageHeight = clamp(element.height(), 16, Math.max(16, maxY - cursorY));
                    int imageX = x + Math.max(0, (width - imageWidth) / 2);
                    if (cursorY + imageHeight > maxY) {
                        graphics.drawString(this.font, Component.literal("..."), x, cursorY, TEXT, false);
                        return maxY + 1;
                    }
                    drawCycleImage(graphics, imageX, cursorY, imageWidth, imageHeight, element);
                    cursorY += imageHeight + element.spacingAfter();
                }
                case "recipe" -> {
                    int recipeWidth = clamp(element.width(), 76, width);
                    int recipeHeight = Math.max(58, element.height());
                    int recipeX = x + Math.max(0, (width - recipeWidth) / 2);
                    if (cursorY + recipeHeight > maxY) {
                        graphics.drawString(this.font, Component.literal("..."), x, cursorY, TEXT, false);
                        return maxY + 1;
                    }
                    drawRecipe(graphics, element, recipeX, cursorY, recipeWidth, recipeHeight, mouseX, mouseY);
                    cursorY += recipeHeight + element.spacingAfter();
                }
                case "pairs" -> {
                    int pairsHeight = pairsHeight(element);
                    if (cursorY + pairsHeight > maxY) {
                        graphics.drawString(this.font, Component.literal("..."), x, cursorY, TEXT, false);
                        return maxY + 1;
                    }
                    drawPairs(graphics, element, x, cursorY, width, mouseX, mouseY);
                    cursorY += pairsHeight + element.spacingAfter();
                }
                case "process" -> {
                    if (cursorY + 18 > maxY) {
                        graphics.drawString(this.font, Component.literal("..."), x, cursorY, TEXT, false);
                        return maxY + 1;
                    }
                    drawProcess(graphics, element, x, cursorY, width, mouseX, mouseY);
                    cursorY += 18 + element.spacingAfter();
                }
                case "table" -> {
                    cursorY = drawTable(graphics, element, x, cursorY, width);
                    cursorY += element.spacingAfter();
                }
                case "columns" -> {
                    int columnHeight = drawColumns(graphics, element, x, cursorY, width, maxY, mouseX, mouseY);
                    if (columnHeight < 0) {
                        graphics.drawString(this.font, Component.literal("..."), x, cursorY, TEXT, false);
                        return maxY + 1;
                    }
                    cursorY += columnHeight + element.spacingAfter();
                }
                case "row" -> {
                    int rowHeight = drawRow(graphics, element.children(), x, cursorY, width, maxY, element.gap(), mouseX, mouseY);
                    if (rowHeight < 0) {
                        graphics.drawString(this.font, Component.literal("..."), x, cursorY, TEXT, false);
                        return maxY + 1;
                    }
                    cursorY += rowHeight + element.spacingAfter();
                }
                case "space" -> cursorY += Math.max(0, element.height());
                case "link" -> {
                    cursorY = drawLink(graphics, element, x, cursorY, width, maxY, mouseX, mouseY);
                    cursorY += element.spacingAfter();
                }
                default -> {
                    cursorY = drawWrappedText(graphics, element.text(), x, cursorY, width, maxY, TEXT);
                    cursorY += element.spacingAfter();
                }
            }
        }
        return cursorY;
    }

    /**
     * [stated] Nov 13 - "a link to it": {@code {"type": "link", "text": "...", "target": "Section/Page"}} opens that
     * page of this book when clicked (the page part is optional). Drawn like text, underlined, in link blue.
     */
    private int drawLink(GuiGraphics graphics, ManualElement element, int x, int y, int width, int maxY, int mouseX, int mouseY) {
        if (element.text().isBlank()) {
            return y;
        }
        List<FormattedCharSequence> wrapped = this.font.split(
            Component.literal(element.text()).withStyle(net.minecraft.ChatFormatting.UNDERLINE),
            width
        );
        int height = wrapped.size() * 9;
        int widest = 0;
        for (FormattedCharSequence line : wrapped) {
            widest = Math.max(widest, this.font.width(line));
        }
        boolean hovered = mouseX >= x && mouseX < x + widest && mouseY >= y && mouseY < y + height;
        int textY = y;
        for (FormattedCharSequence line : wrapped) {
            if (textY + 9 > maxY) {
                return maxY + 1;
            }
            graphics.drawString(this.font, line, x, textY, hovered ? LINK_HOVER : LINK, false);
            textY += 9;
        }
        if (!element.target().isBlank()) {
            this.linkHits.add(new LinkHit(x, y, x + widest, y + height, element.target()));
        }
        return textY;
    }

    /** Opens "Section/Page" (or just "Section"), matched case-insensitively. False when nothing matches. */
    private boolean openTarget(String target) {
        String[] parts = target.split("/", 2);
        for (int s = 0; s < this.sections.size(); s++) {
            if (!this.sections.get(s).title().equalsIgnoreCase(parts[0].trim())) {
                continue;
            }
            setSection(s);
            if (parts.length > 1) {
                List<ManualPage> pages = this.sections.get(s).pages();
                for (int p = 0; p < pages.size(); p++) {
                    if (pages.get(p).title().equalsIgnoreCase(parts[1].trim())) {
                        setPage(p);
                        break;
                    }
                }
            }
            return true;
        }
        return false;
    }

    private int drawColumns(GuiGraphics graphics, ManualElement element, int x, int y, int width, int maxY, int mouseX, int mouseY) {
        int gap = Math.max(0, element.gap());
        int leftWidth = element.leftWidth() > 0 ? element.leftWidth() : (width - gap) / 2;
        int rightWidth = element.rightWidth() > 0 ? element.rightWidth() : width - gap - leftWidth;
        leftWidth = clamp(leftWidth, 20, Math.max(20, width - gap - 20));
        rightWidth = clamp(rightWidth, 20, Math.max(20, width - gap - leftWidth));
        int totalWidth = leftWidth + gap + rightWidth;
        int startX = x + Math.max(0, (width - totalWidth) / 2);
        int leftEnd = drawPageElements(graphics, element.left(), startX, y, leftWidth, maxY, mouseX, mouseY);
        int rightEnd = drawPageElements(graphics, element.right(), startX + leftWidth + gap, y, rightWidth, maxY, mouseX, mouseY);
        int used = Math.max(leftEnd, rightEnd) - y;
        return used < 0 || y + used > maxY + 8 ? -1 : used;
    }

    private int drawRow(
        GuiGraphics graphics,
        List<ManualElement> children,
        int x,
        int y,
        int width,
        int maxY,
        int gap,
        int mouseX,
        int mouseY
    ) {
        if (children == null || children.isEmpty()) {
            return 0;
        }
        int safeGap = Math.max(0, gap);
        int totalWidth = Math.max(0, safeGap * (children.size() - 1));
        int rowHeight = 0;
        for (ManualElement child : children) {
            if (child == null) {
                continue;
            }
            String type = child.type().toLowerCase(Locale.ROOT);
            if ("text".equals(type) || "header".equals(type) || "bullet".equals(type)) {
                totalWidth += Math.max(24, Math.min(width, child.width()));
                rowHeight = Math.max(rowHeight, Math.max(18, child.height()));
            } else {
                totalWidth += Math.max(16, child.width());
                rowHeight = Math.max(rowHeight, Math.max(16, child.height()));
            }
        }
        if (y + rowHeight > maxY) {
            return -1;
        }
        int cursorX = x + Math.max(0, (width - totalWidth) / 2);
        for (ManualElement child : children) {
            if (child == null) {
                continue;
            }
            int childWidth = Math.max(16, Math.min(width, child.width()));
            int childHeight = Math.max(16, child.height());
            String type = child.type().toLowerCase(Locale.ROOT);
            if ("image".equals(type)) {
                drawManualImage(graphics, cursorX, y, childWidth, Math.min(rowHeight, childHeight), child);
            } else if ("cycle_image".equals(type)) {
                drawCycleImage(graphics, cursorX, y, childWidth, Math.min(rowHeight, childHeight), child);
            } else if ("recipe".equals(type)) {
                drawRecipe(graphics, child, cursorX, y, childWidth, Math.min(rowHeight, childHeight), mouseX, mouseY);
            } else if ("item".equals(type)) {
                drawRecipeStack(graphics, stackFromId(child.item()), cursorX, y, mouseX, mouseY);
            } else if ("header".equals(type)) {
                drawWrappedText(graphics, child.text(), cursorX, y, childWidth, y + rowHeight, HEADER);
            } else if ("bullet".equals(type)) {
                graphics.drawString(this.font, Component.literal("\u2022"), cursorX, y, TEXT, false);
                drawWrappedText(graphics, child.text(), cursorX + 9, y, childWidth - 9, y + rowHeight, TEXT);
            } else if ("text".equals(type)) {
                drawWrappedText(graphics, child.text(), cursorX, y, childWidth, y + rowHeight, TEXT);
            }
            cursorX += childWidth + safeGap;
        }
        return rowHeight;
    }

    private void drawCycleImage(GuiGraphics graphics, int x, int y, int width, int height, ManualElement element) {
        List<String> images = element.images();
        if (images == null || images.isEmpty()) {
            drawManualImage(graphics, x, y, width, height, element);
            return;
        }
        int ticks = Math.max(1, element.ticks());
        long frameClock = System.currentTimeMillis() / Math.max(1L, ticks * 50L);
        String image = images.get((int) (frameClock % images.size()));
        drawImage(graphics, x, y, width, height, image, element.showBorder());
    }

    private void drawRecipe(GuiGraphics graphics, ManualElement element, int x, int y, int width, int height, int mouseX, int mouseY) {
        int slotSize = 18;
        int gridX = x;
        int gridY = y + Math.max(0, (height - 54) / 2);
        List<String> items = element.items();
        for (int index = 0; index < 9; index++) {
            int slotX = gridX + (index % 3) * slotSize;
            int slotY = gridY + (index / 3) * slotSize;
            drawRecipeSlot(graphics, slotX, slotY);
            if (items != null && index < items.size()) {
                drawRecipeStack(graphics, stackFromId(items.get(index)), slotX + 1, slotY + 1, mouseX, mouseY);
            }
        }
        graphics.drawString(this.font, Component.literal("\u2192"), gridX + 61, gridY + 20, MUTED_TEXT, false);
        int resultX = gridX + 82;
        int resultY = gridY + 18;
        drawRecipeSlot(graphics, resultX, resultY);
        drawRecipeStack(graphics, stackFromId(element.result()), resultX + 1, resultY + 1, mouseX, mouseY);
    }

    /** input slot, arrow, the machine that does it, arrow, output slot - centred on one 18px row. */
    private void drawProcess(GuiGraphics graphics, ManualElement element, int x, int y, int width, int mouseX, int mouseY) {
        int start = x + Math.max(0, (width - PROCESS_WIDTH) / 2);
        drawRecipeSlot(graphics, start, y);
        drawRecipeStack(graphics, stackFromId(element.input()), start + 1, y + 1, mouseX, mouseY);
        int arrowX = start + 22;
        graphics.drawString(this.font, Component.literal("\u2192"), arrowX, y + 5, MUTED_TEXT, false);
        drawRecipeStack(graphics, stackFromId(element.station()), arrowX + 10, y + 1, mouseX, mouseY);
        graphics.drawString(this.font, Component.literal("\u2192"), arrowX + 28, y + 5, MUTED_TEXT, false);
        int resultX = arrowX + 40;
        drawRecipeSlot(graphics, resultX, y);
        drawRecipeStack(graphics, stackFromId(element.result()), resultX + 1, y + 1, mouseX, mouseY);
    }

    /** Width of one "pairs" cell's content: an icon, the arrow, an icon. */
    private static final int PAIR_WIDTH = 46;

    /** One 18px line per {@code columns} pairs. */
    private static int pairsHeight(ManualElement element) {
        int columns = Math.max(1, element.columns());
        return ((element.pairs().size() + columns - 1) / columns) * 18;
    }

    /**
     * One-line recipes, {@code columns} to a line: input icon, arrow, output icon (with its count). Each cell is
     * centred in its share of the width - the same positions as the approved mockup. Both icons name themselves on
     * hover.
     */
    private void drawPairs(GuiGraphics graphics, ManualElement element, int x, int y, int width, int mouseX, int mouseY) {
        int columns = Math.max(1, element.columns());
        int cellWidth = width / columns;
        List<List<String>> pairs = element.pairs();
        for (int i = 0; i < pairs.size(); i++) {
            List<String> pair = pairs.get(i);
            if (pair == null || pair.size() < 2) {
                continue;
            }
            int cellX = x + (i % columns) * cellWidth + Math.max(0, (cellWidth - PAIR_WIDTH) / 2);
            int cellY = y + (i / columns) * 18;
            drawRecipeStack(graphics, stackFromId(pair.get(0)), cellX, cellY, mouseX, mouseY);
            graphics.drawString(this.font, Component.literal("\u2192"), cellX + 19, cellY + 4, MUTED_TEXT, false);
            drawRecipeStack(graphics, stackFromId(pair.get(1)), cellX + 30, cellY, mouseX, mouseY);
        }
    }

    /** A plain text table; the first row is the header, drawn in the header colour over a divider. */
    private int drawTable(GuiGraphics graphics, ManualElement element, int x, int y, int width) {
        List<Integer> widths = element.columnWidths();
        List<List<String>> rows = element.rows();
        if (widths.isEmpty() || rows.isEmpty()) {
            return y;
        }
        int total = 0;
        for (int w : widths) {
            total += w;
        }
        int startX = x + Math.max(0, (width - total) / 2);
        int cursorY = y;
        for (int r = 0; r < rows.size(); r++) {
            int cellX = startX;
            List<String> row = rows.get(r);
            for (int c = 0; c < row.size() && c < widths.size(); c++) {
                String cell = row.get(c) == null ? "" : row.get(c);
                // Cells never overflow their column: trim rather than overlap the next one.
                while (this.font.width(cell) > widths.get(c) - 2 && cell.length() > 1) {
                    cell = cell.substring(0, cell.length() - 1);
                }
                graphics.drawString(this.font, Component.literal(cell), cellX, cursorY, r == 0 ? HEADER : TEXT, false);
                cellX += widths.get(c);
            }
            cursorY += 10;
            if (r == 0) {
                graphics.fill(startX, cursorY - 1, startX + total, cursorY, 0x66303030);
                cursorY += 1;
            }
        }
        return cursorY;
    }

    private void drawRecipeSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0x80303030);
        graphics.fill(x, y, x + 18, y + 1, IMAGE_BORDER);
        graphics.fill(x, y + 17, x + 18, y + 18, IMAGE_BORDER);
        graphics.fill(x, y, x + 1, y + 18, IMAGE_BORDER);
        graphics.fill(x + 17, y, x + 18, y + 18, IMAGE_BORDER);
    }

    private void drawRecipeStack(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
        if (stack.isEmpty()) {
            return;
        }
        graphics.renderItem(stack, x, y);
        graphics.renderItemDecorations(this.font, stack, x, y);
        if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
            this.hoveredItem = stack;
        }
    }

    /** "namespace:path" or "namespace:path*count"; an unknown id is simply not drawn. */
    private static ItemStack stackFromId(String id) {
        if (id == null || id.isBlank() || "minecraft:air".equals(id)) {
            return ItemStack.EMPTY;
        }
        String itemId = id;
        int count = 1;
        int star = id.indexOf('*');
        if (star > 0) {
            itemId = id.substring(0, star);
            try {
                count = Math.max(1, Integer.parseInt(id.substring(star + 1).trim()));
            } catch (NumberFormatException ignored) {
                count = 1;
            }
        }
        ResourceLocation location = ResourceLocation.tryParse(itemId);
        if (location == null || !BuiltInRegistries.ITEM.containsKey(location)) {
            return ItemStack.EMPTY;
        }
        Item item = BuiltInRegistries.ITEM.get(location);
        return new ItemStack(item, count);
    }

    private void drawManualImage(GuiGraphics graphics, int x, int y, int width, int height, ManualElement element) {
        if (element.image() == null || element.image().isBlank()) {
            drawImagePlaceholder(graphics, x, y, width, height, element.label(), element.showBorder());
        } else {
            drawImage(graphics, x, y, width, height, element.image(), element.showBorder());
        }
    }

    private int drawWrappedText(GuiGraphics graphics, String text, int x, int y, int width, int maxY, int color) {
        if (text == null || text.isBlank()) {
            return y;
        }
        int textY = y;
        List<FormattedCharSequence> wrapped = this.font.split(Component.literal(text), width);
        for (FormattedCharSequence line : wrapped) {
            if (textY + 9 > maxY) {
                graphics.drawString(this.font, Component.literal("..."), x, textY, color, false);
                return maxY + 1;
            }
            graphics.drawString(this.font, line, x, textY, color, false);
            textY += 9;
        }
        return textY;
    }

    private void drawImage(GuiGraphics graphics, int x, int y, int width, int height, String image, boolean showBorder) {
        ResourceLocation texture = textureLocation(image);
        graphics.blit(texture, x, y, 0.0F, 0.0F, width, height, width, height);
        if (showBorder) {
            graphics.fill(x, y, x + width, y + 1, IMAGE_BORDER);
            graphics.fill(x, y + height - 1, x + width, y + height, IMAGE_BORDER);
            graphics.fill(x, y, x + 1, y + height, IMAGE_BORDER);
            graphics.fill(x + width - 1, y, x + width, y + height, IMAGE_BORDER);
        }
    }

    private void drawImagePlaceholder(GuiGraphics graphics, int x, int y, int width, int height, String label, boolean showBorder) {
        graphics.fill(x, y, x + width, y + height, IMAGE_FILL);
        if (showBorder) {
            graphics.fill(x, y, x + width, y + 1, IMAGE_BORDER);
            graphics.fill(x, y + height - 1, x + width, y + height, IMAGE_BORDER);
            graphics.fill(x, y, x + 1, y + height, IMAGE_BORDER);
            graphics.fill(x + width - 1, y, x + width, y + height, IMAGE_BORDER);
        }
        List<FormattedCharSequence> lines = this.font.split(
            Component.literal(label == null || label.isBlank() ? "Image" : label),
            width - 6
        );
        int textY = y + Math.max(4, (height - lines.size() * 9) / 2);
        for (FormattedCharSequence line : lines) {
            graphics.drawString(this.font, line, x + 3, textY, MUTED_TEXT, false);
            textY += 9;
        }
    }

    // ------------------------------------------------------------------------------------------------------------
    // Navigation
    // ------------------------------------------------------------------------------------------------------------

    private ManualSection currentSection() {
        return this.sections.get(this.sectionIndex);
    }

    private ManualPage currentPage() {
        return currentSection().pages().get(this.pageIndex);
    }

    private void previousSection() {
        setSection(this.sectionIndex <= 0 ? this.sections.size() - 1 : this.sectionIndex - 1);
    }

    private void nextSection() {
        setSection((this.sectionIndex + 1) % this.sections.size());
    }

    private void previousPage() {
        setPage(this.pageIndex <= 0 ? currentSection().pages().size() - 1 : this.pageIndex - 1);
    }

    private void nextPage() {
        setPage((this.pageIndex + 1) % currentSection().pages().size());
    }

    private void setSection(int sectionIndex) {
        this.sectionIndex = clamp(sectionIndex, 0, this.sections.size() - 1);
        this.pageIndex = 0;
        this.scrollAmount = 0;
        this.contentHeight = 0;
        this.maxScroll = 0;
        keepSectionOnRail();
        rebuildManualWidgets();
    }

    private void setPage(int pageIndex) {
        this.pageIndex = clamp(pageIndex, 0, currentSection().pages().size() - 1);
        this.scrollAmount = 0;
        this.contentHeight = 0;
        this.maxScroll = 0;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------------------------------------------------

    /**
     * Whether a {@code required_mod} gate is satisfied. Generic on purpose: any section, page or element can be gated
     * on any mod id with one JSON field. Absent or blank means ungated; an unresolvable id hides the content rather
     * than crashing the screen.
     */
    private static boolean isModPresent(String modId) {
        if (modId == null || modId.isBlank()) {
            return true;
        }
        try {
            return com.blib.api.BLibAPI.createMod(modId.trim()).isLoaded();
        } catch (Exception ignored) {
            return false;
        }
    }

    private static List<ManualSection> loadManualSections(ResourceLocation manualJson) {
        try {
            Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(manualJson);
            if (resource.isPresent()) {
                try (Reader reader = resource.get().openAsReader()) {
                    ManualData data = GSON.fromJson(reader, ManualData.class);
                    List<ManualSection> parsed = normalize(data);
                    if (!parsed.isEmpty()) {
                        return parsed;
                    }
                }
            }
        } catch (Exception ignored) {
            // Broken JSON must never crash the client: fall through to the one-page notice.
        }
        return fallbackSections();
    }

    private static List<ManualSection> normalize(ManualData data) {
        List<ManualSection> result = new ArrayList<>();
        if (data == null || data.sections == null) {
            return result;
        }
        for (ManualSectionData sectionData : data.sections) {
            if (
                sectionData == null || sectionData.title == null || sectionData.title.isBlank() || !isModPresent(sectionData.required_mod)
            ) {
                continue;
            }
            List<ManualPage> pages = new ArrayList<>();
            if (sectionData.pages != null) {
                for (ManualPageData pageData : sectionData.pages) {
                    if (pageData == null || !isModPresent(pageData.required_mod)) {
                        continue;
                    }
                    String title = pageData.title == null || pageData.title.isBlank() ? sectionData.title : pageData.title;
                    List<ManualElement> elements = normalizeElementList(pageData.elements);
                    if (elements.isEmpty()) {
                        elements = List.of(ManualElement.text("Manual page pending content."));
                    }
                    pages.add(new ManualPage(title, elements));
                }
            }
            // A section whose every page was gated away disappears from the rail entirely.
            if (!pages.isEmpty()) {
                result.add(new ManualSection(sectionData.title, List.copyOf(pages)));
            }
        }
        return result;
    }

    private static List<ManualElement> normalizeElementList(List<ManualElementData> source) {
        List<ManualElement> elements = new ArrayList<>();
        if (source != null) {
            for (ManualElementData child : source) {
                if (child != null && isModPresent(child.required_mod)) {
                    elements.add(normalizeElement(child));
                }
            }
        }
        return List.copyOf(elements);
    }

    private static ManualElement normalizeElement(ManualElementData data) {
        List<List<String>> rows = new ArrayList<>();
        if (data.rows != null) {
            for (List<String> row : data.rows) {
                rows.add(row == null ? List.of() : List.copyOf(row));
            }
        }
        return new ManualElement(
            valueOr(data.type, "text"),
            valueOr(data.text, ""),
            valueOr(data.image, ""),
            valueOr(data.label, "Image"),
            data.width <= 0 ? 112 : data.width,
            data.height <= 0 ? 56 : data.height,
            Math.max(0, data.spacing_after),
            Math.max(0, data.gap <= 0 ? 6 : data.gap),
            Math.max(1, data.ticks <= 0 ? 30 : data.ticks),
            valueOr(data.result, ""),
            valueOr(data.input, ""),
            valueOr(data.station, ""),
            valueOr(data.item, ""),
            data.images == null ? List.of() : List.copyOf(data.images),
            data.items == null ? List.of() : List.copyOf(data.items),
            normalizeElementList(data.children),
            Math.max(0, data.left_width),
            Math.max(0, data.right_width),
            normalizeElementList(data.left),
            normalizeElementList(data.right),
            data.show_border == null || data.show_border,
            data.column_widths == null ? List.of() : List.copyOf(data.column_widths),
            List.copyOf(rows),
            valueOr(data.target, ""),
            copyPairs(data.pairs),
            data.columns <= 0 ? 3 : data.columns
        );
    }

    private static List<List<String>> copyPairs(List<List<String>> source) {
        List<List<String>> pairs = new ArrayList<>();
        if (source != null) {
            for (List<String> pair : source) {
                pairs.add(pair == null ? List.of() : List.copyOf(pair));
            }
        }
        return List.copyOf(pairs);
    }

    private static List<ManualSection> fallbackSections() {
        return List.of(
            new ManualSection(
                "Manual",
                List.of(new ManualPage("Weyland-Yutani", List.of(ManualElement.text("This manual could not be loaded."))))
            )
        );
    }

    private static ResourceLocation textureLocation(String image) {
        ResourceLocation parsed = image.contains(":")
            ? ResourceLocation.parse(image)
            : ResourceLocation.fromNamespaceAndPath(Human.MOD_ID, image);
        String path = parsed.getPath();
        if (!path.startsWith("textures/")) {
            path = "textures/" + path;
        }
        if (!path.endsWith(".png")) {
            path = path + ".png";
        }
        return ResourceLocation.fromNamespaceAndPath(parsed.getNamespace(), path);
    }

    private static int clamp(int value, int min, int max) {
        if (max < min) {
            return min;
        }
        return Math.max(min, Math.min(max, value));
    }

    private static String valueOr(String value, String fallback) {
        return value == null ? fallback : value;
    }

    // ------------------------------------------------------------------------------------------------------------
    // Model
    // ------------------------------------------------------------------------------------------------------------

    private record ManualSection(
        String title,
        List<ManualPage> pages
    ) {}

    private record ManualPage(
        String title,
        List<ManualElement> elements
    ) {}

    private record ManualElement(
        String type,
        String text,
        String image,
        String label,
        int width,
        int height,
        int spacingAfter,
        int gap,
        int ticks,
        String result,
        String input,
        String station,
        String item,
        List<String> images,
        List<String> items,
        List<ManualElement> children,
        int leftWidth,
        int rightWidth,
        List<ManualElement> left,
        List<ManualElement> right,
        boolean showBorder,
        List<Integer> columnWidths,
        List<List<String>> rows,
        String target,
        List<List<String>> pairs,
        int columns
    ) {

        static ManualElement text(String text) {
            return new ManualElement(
                "text",
                text,
                "",
                "Image",
                112,
                56,
                6,
                6,
                30,
                "",
                "",
                "",
                "",
                List.of(),
                List.of(),
                List.of(),
                0,
                0,
                List.of(),
                List.of(),
                true,
                List.of(),
                List.of(),
                "",
                List.of(),
                3
            );
        }
    }

    /** Gson DTOs - snake_case keys straight from the JSON, same as the field manual. */
    private static class ManualData {

        List<ManualSectionData> sections;
    }

    private static class ManualSectionData {

        String title;

        String required_mod;

        List<ManualPageData> pages;
    }

    private static class ManualPageData {

        String title;

        String required_mod;

        List<ManualElementData> elements;
    }

    private static class ManualElementData {

        String type;

        String text;

        String image;

        String label;

        String required_mod;

        int width;

        int height;

        int spacing_after = 5;

        int gap = 6;

        int ticks = 30;

        String result;

        String input;

        String station;

        String item;

        int left_width;

        int right_width;

        Boolean show_border;

        List<String> images;

        List<String> items;

        List<Integer> column_widths;

        List<List<String>> rows;

        List<ManualElementData> children;

        List<ManualElementData> left;

        List<ManualElementData> right;

        /** For "link": the "Section/Page" it opens. */
        String target;

        /** For "pairs": each one-line recipe as [input, output]. */
        List<List<String>> pairs;

        /** For "pairs": how many to a line. */
        int columns;
    }
}
