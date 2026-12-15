package dev.spiritarts.client.hud;

/** Where the SE pips, ability slots and dome icon go, stacked above vanilla's right-hand status bars. */
public final class HudLayout {
    private HudLayout() {}

    /** Width of ten 9px pips spaced 8px apart, like hunger. */
    public static final int PIPS_W = 81;
    public static final int SLOT = 22;
    private static final int ROW = 10;
    /** Top of vanilla's hunger row, measured from the bottom of the screen. */
    private static final int HUNGER_ROW = 39;

    public record Layout(int pipsX, int pipsY, int slotsX, int slotsY, int domeX, int domeY) {}

    /**
     * @param airShown       vanilla is drawing air bubbles (they go one row above hunger / mount hearts)
     * @param mountHeartRows rows of mount hearts being drawn; they replace the hunger row and grow upward
     * @param hungerHidden   vanilla draws no hunger row (riding, or no status bars as in creative)
     */
    public static Layout compute(int screenW, int screenH, boolean airShown, int mountHeartRows, boolean hungerHidden) {
        int rowsBelow = mountHeartRows > 0 ? mountHeartRows : hungerHidden ? 0 : 1;
        int pipsY = screenH - HUNGER_ROW - ROW * rowsBelow - (airShown ? ROW : 0);
        int right = screenW / 2 + 91;
        int pipsX = right - PIPS_W;
        int slotsX = right - 3 * SLOT;
        int slotsY = pipsY - 4 - SLOT;
        int domeX = slotsX - 2 - 16;
        int domeY = slotsY + (SLOT - 16) / 2;
        return new Layout(pipsX, pipsY, slotsX, slotsY, domeX, domeY);
    }
}
