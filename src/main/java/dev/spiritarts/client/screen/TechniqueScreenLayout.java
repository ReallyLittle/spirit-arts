package dev.spiritarts.client.screen;

/** The technique screen's geometry, laid out like the Origins picker: a 176x182 window centred on screen. */
public final class TechniqueScreenLayout {
    private TechniqueScreenLayout() {}

    public static final int W = 176, H = 182;
    /** Content column: x offset, text wrap width, first line, and the visible band (window-relative). */
    public static final int CONTENT_X = 18, WRAP = 128, CONTENT_TOP = 46, VIEW_TOP = 38, VIEW_BOTTOM = 172;
    public static final int SLOT_X = 155, SLOT_Y = 35, SLOT_H = 134;
    public static final int THUMB_X = 156, THUMB_W = 6, THUMB_H = 27;
    private static final int THUMB_TRAVEL = SLOT_H - THUMB_H - 2;

    public record Layout(int left, int top) {
        public int titleY() { return top - 26; }
        /** The roll screen's tier and odds line, between the title and the window. */
        public int rollInfoY() { return top - 12; }
        public int buttonY() { return top + H + 5; }

        public int thumbY(float scroll, float maxScroll) {
            float f = maxScroll <= 0 ? 0 : Math.min(1f, Math.max(0f, scroll / maxScroll));
            return top + SLOT_Y + 1 + Math.round(THUMB_TRAVEL * f);
        }

        /** Scroll position for a thumb whose top is dragged to {@code thumbTop}. */
        public float scrollFor(double thumbTop, float maxScroll) {
            double f = (thumbTop - (top + SLOT_Y + 1)) / THUMB_TRAVEL;
            return (float) (Math.min(1, Math.max(0, f)) * maxScroll);
        }
    }

    public static Layout compute(int screenW, int screenH) {
        return new Layout((screenW - W) / 2, (screenH - H) / 2);
    }
}
