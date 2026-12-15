package dev.spiritarts.client.screen;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Draws the shared row style (icon, name, stats on the right, one-line summary) and builds row tooltips. */
final class Rows {
    private Rows() {}

    static final int NAME = 0x404040;
    static final int STATS = 0x6A6A6A;
    static final int SUMMARY = 0x5A5A5A;
    static final int LOCKED = 0x9A2A2A;
    private static final int HOVER = 0x40FFFFFF;
    private static final int TOOLTIP_WIDTH = 200;

    /** @return whether the mouse is over the row */
    static boolean draw(DrawContext ctx, TextRenderer tr, Identifier icon, Text name, String stats, String summary,
                        int summaryColor, int x, int y, int w, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x - 3 && mouseX < x + w + 3 && mouseY >= y - 2
                && mouseY < y + TechniqueScreenLayout.ROW_HEIGHT + 1;
        if (hovered) ctx.fill(x - 3, y - 2, x + w + 3, y + TechniqueScreenLayout.ROW_HEIGHT + 1, HOVER);
        ctx.drawGuiTexture(icon, x, y + 2, 16, 16);
        ctx.drawText(tr, name, x + 20, y + 1, NAME, false);
        if (!stats.isEmpty()) ctx.drawText(tr, stats, x + w - tr.getWidth(stats), y + 1, STATS, false);
        ctx.drawText(tr, tr.trimToWidth(summary, w - 20), x + 20, y + 11, summaryColor, false);
        return hovered;
    }

    static List<OrderedText> tooltip(TextRenderer tr, Text name, String stats, String description) {
        List<OrderedText> lines = new ArrayList<>();
        lines.add(name.copy().formatted(Formatting.WHITE).asOrderedText());
        if (!stats.isEmpty()) lines.add(Text.literal(stats).formatted(Formatting.AQUA).asOrderedText());
        lines.addAll(tr.wrapLines(Text.literal(description).formatted(Formatting.GRAY), TOOLTIP_WIDTH));
        return lines;
    }

    static String tr(String key) {
        return Text.translatable(key).getString();
    }
}
