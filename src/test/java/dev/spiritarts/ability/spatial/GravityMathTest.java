package dev.spiritarts.ability.spatial;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GravityMathTest {
    @Test
    void outsideRadiusUnchanged() {
        Vec3d v = new Vec3d(0.1, 0, 0);
        assertSame(v, GravityMath.pull(new Vec3d(10, 0, 0), v, Vec3d.ZERO, 9));
    }

    @Test
    void pullsTowardCenter() {
        Vec3d result = GravityMath.pull(new Vec3d(5, 0, 0), Vec3d.ZERO, Vec3d.ZERO, 9);
        assertTrue(result.x < 0, "pulled toward the orb: " + result);
    }

    @Test
    void capsNearCore() {
        Vec3d result = GravityMath.pull(new Vec3d(1, 0, 0), new Vec3d(-3, 0, 0), Vec3d.ZERO, 9);
        assertTrue(result.length() <= 0.5 + 1e-9, "capped so it can't overshoot: " + result);
    }
}
