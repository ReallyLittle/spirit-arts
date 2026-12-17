package dev.spiritarts.ability.spatial;

/** Hollow Purple costs a share of the caster's whole energy bar, never less than the flat cost in data. */
public final class PurpleCost {
    private PurpleCost() {}

    public static float of(float maxSe, double fraction, float flat) {
        return Math.max(flat, (float) (maxSe * fraction));
    }
}
