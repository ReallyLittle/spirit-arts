package dev.spiritarts.client.hud;

/** Spirit Energy as ten pips, like the hunger bar: each pip is 10% of max. */
public final class SePips {
    private SePips() {}

    public enum Pip { FULL, HALF, EMPTY }

    public static final int COUNT = 10;

    /** pips[0] is the first to fill (drawn rightmost, like hunger). */
    public static Pip[] states(float current, float max) {
        Pip[] pips = new Pip[COUNT];
        float step = Math.max(max, 1e-3f) / COUNT;
        for (int i = 0; i < COUNT; i++) {
            float fill = (current - step * i) / step;
            pips[i] = fill >= 1f ? Pip.FULL : fill >= 0.5f ? Pip.HALF : Pip.EMPTY;
        }
        return pips;
    }
}
