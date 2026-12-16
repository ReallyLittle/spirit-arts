package dev.spiritarts.ability.spatial;

/** Strain, the price of Spatial Manipulation: heavy use fills it, and a full meter leaves you Strained. Pure rules. */
public final class StrainRules {
    private StrainRules() {}

    public static final float MAX = 100f;
    /** 2 per second. */
    public static final float DECAY_PER_TICK = 0.1f;
    /** Strain holds for 3 s after the last gain before it starts to drain. */
    public static final int DECAY_DELAY = 60;
    /** 15 s Strained: Infinity off, technique locked. */
    public static final int STRAINED_TICKS = 300;
    /** Where the meter sits after being Strained. */
    public static final float RESET_TO = 40f;

    public static final float BLUE = 10f, BLUE_DASH = 6f, RED = 10f, PURPLE = 45f, DOME = 60f, INFINITY_STOP = 2f;

    /** @param sinceGain ticks since the last gain; @param strainedTicks ticks of Strained left (0 = not Strained) */
    public record State(float strain, int sinceGain, int strainedTicks) {}

    public static State add(State s, float amount) {
        if (strained(s) || amount <= 0) return s;
        float next = s.strain() + amount;
        if (next >= MAX) return new State(RESET_TO, 0, STRAINED_TICKS);
        return new State(next, 0, 0);
    }

    public static State tick(State s) {
        if (strained(s)) return new State(s.strain(), 0, s.strainedTicks() - 1);
        if (s.sinceGain() < DECAY_DELAY) return new State(s.strain(), s.sinceGain() + 1, 0);
        return new State(Math.max(0f, s.strain() - DECAY_PER_TICK), s.sinceGain(), 0);
    }

    public static boolean strained(State s) { return s.strainedTicks() > 0; }
}
