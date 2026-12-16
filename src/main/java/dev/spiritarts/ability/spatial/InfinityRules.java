package dev.spiritarts.ability.spatial;

/** What Infinity stops, what it costs, and how hard it slows things. Pure rules. */
public final class InfinityRules {
    private InfinityRules() {}

    /** MELEE and PROJECTILE are attacks Infinity can stop; the rest always get through. */
    public enum Kind { MELEE, PROJECTILE, SURE_HIT, ERASE, WORLD }

    public static float stopCost(float damage) { return 8f + 2f * damage; }

    public static boolean blocks(Kind kind, boolean attackerInSimpleDomain, boolean strained, float se, float damage) {
        if (kind != Kind.MELEE && kind != Kind.PROJECTILE) return false;
        if (attackerInSimpleDomain || strained) return false;
        return se >= stopCost(damage);
    }

    /** Speed multiplier for something {@code dist} blocks from the holder: near 1 at the field edge, 0 at the shell. */
    public static double slowFactor(double dist, double field, double shell) {
        if (dist <= shell) return 0.0;
        double t = Math.min(1.0, (dist - shell) / (field - shell));
        return 0.1 * t + 0.85 * t * t;
    }

    /** Whether a position this far from the holder is still outside the shell (never touching). */
    public static boolean holds(double dist, double shell) { return dist > shell; }
}
