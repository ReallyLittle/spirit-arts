package dev.spiritarts.dome;

/** How long Sensory Void's paralysis lasts after the dome ends: one tick per three ticks spent exposed, at most 10 s. */
public final class Linger {
    public static final int MAX_TICKS = 200;
    public static final int DIVISOR = 3;

    private Linger() {}

    public static int ticks(int exposedTicks) {
        return ticks(exposedTicks, MAX_TICKS, DIVISOR);
    }

    public static int ticks(int exposedTicks, int maxTicks, int divisor) {
        return Math.min(maxTicks, exposedTicks / Math.max(1, divisor));
    }
}
