package dev.spiritarts.ability.spatial;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RedRulesTest {
    @Test void knockbackPointsAwayFromTheBurst() {
        Vec3d k = RedRules.knockback(Vec3d.ZERO, new Vec3d(2, 0, 0), 3.5);
        assertTrue(k.x > 3.4 && Math.abs(k.z) < 1e-9 && k.y > 0);
        Vec3d k2 = RedRules.knockback(new Vec3d(5, 0, 5), new Vec3d(5, 0, 3), 3.5);
        assertTrue(k2.z < -3.4);
    }

    @Test void flingBackReversesTheArrow() {
        Vec3d back = RedRules.flingBack(new Vec3d(0, -0.2, 3), 1.5);
        assertEquals(0.0, back.x, 1e-9);
        assertEquals(0.2, back.y, 1e-9);
        assertEquals(-3.0, back.z, 1e-9);
    }

    @Test void slowProjectilesGoBackAtLeastMinSpeed() {
        assertEquals(1.5, RedRules.flingBack(new Vec3d(0.5, 0, 0), 1.5).length(), 1e-9);
    }
}
