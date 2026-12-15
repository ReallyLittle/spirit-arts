package dev.spiritarts.dome;

/** Domain clash numbers: each barrier starts at {@link #START} and is worn down by the other dome every tick. */
public final class ClashMath {
    public static final float START = 100f;
    /** Strength lost when the dome's caster takes a hit during a clash. */
    public static final float HIT_WEAR = 8f;
    private static final float BASE_WEAR = 0.4f;

    private ClashMath() {}

    /** Wear the other dome deals per tick: its refinement, scaled by its caster's remaining SE (half at empty). */
    public static float wearPerTick(float otherRefinement, float otherSeFraction) {
        float f = Math.max(0f, Math.min(1f, otherSeFraction));
        return otherRefinement * (0.5f + 0.5f * f) * BASE_WEAR;
    }
}
