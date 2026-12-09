package com.human.client.screen;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/**
 * Text that always fits its frame. A value wider than its frame scrolls inside it (hold, slide to the end, hold, slide
 * back), clipped to the frame; lists use {@link #joinFit}. The clip takes the screen's absolute origin because vanilla
 * 1.21.1 {@code GuiGraphics.enableScissor} ignores the pose.
 */
public final class TerminalText {

    /** Pixels per second the overflow slides at, and the hold at each end. */
    private static final float SPEED = 20.0F;

    private static final float HOLD_SECONDS = 1.5F;

    private TerminalText() {}

    /**
     * Draws {@code text} in the frame {@code [x, x + width)} at row {@code y} (frame-relative coordinates, the pose
     * already translated by {@code originX, originY}). Right-aligned when it fits and {@code right} is set.
     */
    public static void draw(
        GuiGraphics graphics,
        Font font,
        int originX,
        int originY,
        int x,
        int y,
        int width,
        String text,
        int colour,
        boolean right
    ) {
        var textWidth = font.width(text);
        if (textWidth <= width) {
            var drawX = right ? x + width - textWidth : x;
            graphics.drawString(font, text, drawX, y, colour, false);
            return;
        }
        var overflow = textWidth - width;
        var slide = overflow / SPEED;
        var cycle = 2.0F * (slide + HOLD_SECONDS);
        var t = (Util.getMillis() / 1000.0F) % cycle;
        float offset;
        if (t < HOLD_SECONDS) {
            offset = 0.0F;
        } else if (t < HOLD_SECONDS + slide) {
            offset = (t - HOLD_SECONDS) * SPEED;
        } else if (t < 2.0F * HOLD_SECONDS + slide) {
            offset = overflow;
        } else {
            offset = overflow - (t - 2.0F * HOLD_SECONDS - slide) * SPEED;
        }
        graphics.enableScissor(originX + x, originY + y - 1, originX + x + width, originY + y + 9);
        graphics.drawString(font, text, x - Math.round(offset), y, colour, false);
        graphics.disableScissor();
    }

    /** As many whole entries as fit in {@code width}, then " +N" for the ones left out; at least the first entry. */
    public static String joinFit(Font font, List<String> entries, String separator, int width) {
        if (entries.isEmpty()) {
            return "";
        }
        var all = String.join(separator, entries);
        if (font.width(all) <= width) {
            return all;
        }
        for (int count = entries.size() - 1; count >= 1; count--) {
            var text = String.join(separator, entries.subList(0, count)) + " +" + (entries.size() - count);
            if (font.width(text) <= width) {
                return text;
            }
        }
        return entries.get(0) + " +" + (entries.size() - 1);
    }
}
