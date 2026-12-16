package dev.spiritarts.ability.spatial;

import net.minecraft.util.math.Vec3d;

/** Pure maths for Red. */
public final class RedRules {
    private RedRules() {}

    /** Knockback for something at {@code target} from a burst at {@code burst}: straight away, with some lift. */
    public static Vec3d knockback(Vec3d burst, Vec3d target, double strength) {
        Vec3d away = target.subtract(burst);
        Vec3d flat = new Vec3d(away.x, 0, away.z);
        Vec3d dir = flat.lengthSquared() < 1e-6 ? new Vec3d(0, 1, 0) : flat.normalize();
        return dir.multiply(strength).add(0, 0.45 + strength * 0.12, 0);
    }

    /** A frozen projectile flung back the way it came, at least {@code minSpeed} fast. */
    public static Vec3d flingBack(Vec3d original, double minSpeed) {
        Vec3d back = original.multiply(-1);
        double s = back.length();
        if (s < 1e-6) return Vec3d.ZERO;
        return s < minSpeed ? back.multiply(minSpeed / s) : back;
    }
}
