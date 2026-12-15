package dev.spiritarts.ability.spatial;

import net.minecraft.util.math.Vec3d;

/** The gravity orb's pull: stronger closer in, capped so nothing overshoots the core. */
public final class GravityMath {
    private GravityMath() {}

    public static Vec3d pull(Vec3d entityCenter, Vec3d entityVelocity, Vec3d orbCenter, double pullRadius) {
        Vec3d toCenter = orbCenter.subtract(entityCenter);
        double d = toCenter.length();
        if (d > pullRadius || d < 1e-3) return entityVelocity;
        double strength = 0.08 + 0.22 * (1.0 - d / pullRadius);
        Vec3d v = entityVelocity.multiply(0.7).add(toCenter.normalize().multiply(strength));
        double max = Math.min(1.2, d * 0.5);
        return v.length() > max ? v.normalize().multiply(max) : v;
    }
}
