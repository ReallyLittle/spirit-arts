package dev.spiritarts.dome;

/** How long Sensory Void's paralysis lasts after the dome ends: one tick per 1.5 ticks spent exposed, at most 20 s (matches sensory_void.json). */
public final class Linger {
    public static final int MAX_TICKS = 400;
    public static final double DIVISOR = 1.5;

    private Linger() {}

    public static int ticks(int exposedTicks) {
        return ticks(exposedTicks, MAX_TICKS, DIVISOR);
    }

    public static int ticks(int exposedTicks, int maxTicks, double divisor) {
        return Math.min(maxTicks, (int) (exposedTicks / Math.max(1.0, divisor)));
    }
}
