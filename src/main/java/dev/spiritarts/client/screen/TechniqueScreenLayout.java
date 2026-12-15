package dev.spiritarts.client.screen;

/** Where the technique screen's panel, tabs and rows go for a given (scaled) screen size. */
public final class TechniqueScreenLayout {
    private TechniqueScreenLayout() {}

    public static final int PANEL_W = 256;
    public static final int PANEL_H = 220;
    /** How far the tab strip sticks out above the panel. */
    public static final int TAB_RISE = 28;
    /** Height of one ability/dome row's content (two text lines). */
    public static final int ROW_HEIGHT = 20;
    /** Offset from the panel top where the first ability row may start (header + description + divider). */
    public static final int CONTENT_TOP = 64;
    private static final int MARGIN = 4;
    private static final int BOTTOM_PAD = 6;
    private static final int MIN_SPACING = 18;

    /** @param rowY rowY[0] is the header; rowY[1..3] the abilities; rowY[4] the dome */
    public record Layout(int panelX, int panelY, int panelW, int panelH, int[] rowY, int tabsY) {}

    public static Layout compute(int screenW, int screenH) {
        int panelH = Math.min(PANEL_H, screenH - TAB_RISE - 2 * MARGIN);
        int groupH = TAB_RISE + panelH;
        int tabsY = Math.max(0, (screenH - groupH) / 2);
        int panelY = tabsY + TAB_RISE;
        int panelX = (screenW - PANEL_W) / 2;

        int spacing = Math.max(MIN_SPACING, (panelH - CONTENT_TOP - BOTTOM_PAD) / 4);
        int[] rowY = new int[5];
        rowY[0] = panelY + 8;
        for (int i = 1; i < 5; i++) rowY[i] = panelY + CONTENT_TOP + (i - 1) * spacing;
        return new Layout(panelX, panelY, PANEL_W, panelH, rowY, tabsY);
    }
}
