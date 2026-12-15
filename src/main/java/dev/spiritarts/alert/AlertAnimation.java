package dev.spiritarts.alert;

/** Timing of an alert card: a smooth fade in, about three seconds on screen, a smooth fade out. */
public final class AlertAnimation {
    private AlertAnimation() {}

    public static final long FADE_IN_MS = 400;
    public static final long FADE_OUT_AT_MS = 3400;
    public static final long FADE_OUT_MS = 700;
    public static final long TOTAL_MS = FADE_OUT_AT_MS + FADE_OUT_MS;

    /** Opacity 0..1 at {@code elapsedMs} after the card appeared. */
    public static float alpha(long elapsedMs) {
        if (elapsedMs <= 0 || elapsedMs >= TOTAL_MS) return 0f;
        if (elapsedMs < FADE_IN_MS) return smooth(elapsedMs / (float) FADE_IN_MS);
        if (elapsedMs <= FADE_OUT_AT_MS) return 1f;
        return smooth(1f - (elapsedMs - FADE_OUT_AT_MS) / (float) FADE_OUT_MS);
    }

    public static boolean finished(long elapsedMs) {
        return elapsedMs >= TOTAL_MS;
    }

    private static float smooth(float t) {
        return t * t * (3f - 2f * t);
    }
}
