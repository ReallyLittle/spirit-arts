package dev.spiritarts.ability.spatial;

import net.minecraft.util.math.Vec3d;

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

    /**
     * A body's new velocity near a holder: the part heading toward the holder fades out the closer it gets (zero at
     * the shell), and anything already inside the shell is pushed back out. Horizontal only; bodies above or below
     * the holder are left alone.
     */
    public static Vec3d bodyVelocity(Vec3d holderFeet, Vec3d bodyFeet, double bodyHalfWidth,
                                     double holderMinY, double holderMaxY, double bodyMinY, double bodyMaxY,
                                     Vec3d vel, double field, double shell) {
        if (bodyMaxY < holderMinY - 0.5 || bodyMinY > holderMaxY + 0.5) return vel;
        double dx = bodyFeet.x - holderFeet.x, dz = bodyFeet.z - holderFeet.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        double surface = dist - bodyHalfWidth;
        if (surface > field) return vel;
        Vec3d out = dist < 1e-4 ? new Vec3d(1, 0, 0) : new Vec3d(dx / dist, 0, dz / dist);
        double inward = -(vel.x * out.x + vel.z * out.z);
        Vec3d v = vel;
        if (inward > 0) v = v.add(out.multiply(inward * (1.0 - slowFactor(surface, field, shell))));
        if (surface < shell) v = v.add(out.multiply(Math.min(0.25, (shell - surface) * 0.5)));
        return v;
    }

    /** Whether a position this far from the holder is still outside the shell (never touching). */
    public static boolean holds(double dist, double shell) { return dist > shell; }
}
