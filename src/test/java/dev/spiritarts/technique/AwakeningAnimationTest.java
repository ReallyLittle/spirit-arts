package dev.spiritarts.technique;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AwakeningAnimationTest {
    private static double horizontal(Vec3d v) {
        return Math.sqrt(v.x * v.x + v.z * v.z);
    }

    @Test
    void startsWideAndLow() {
        Vec3d v = AwakeningAnimation.glyphOffset(0, 0, 6);
        assertEquals(2.5, horizontal(v), 0.01);
        assertEquals(0.0, v.y, 1e-9);
    }

    @Test
    void endsTightAndHigh() {
        Vec3d v = AwakeningAnimation.glyphOffset(39, 0, 6);
        assertEquals(0.2, horizontal(v), 0.05);
        assertEquals(1.6, v.y, 0.05);
    }

    @Test
    void indicesSpreadAround() {
        for (int i = 0; i < 6; i++) {
            Vec3d v = AwakeningAnimation.glyphOffset(0, i, 6);
            double expected = Math.toRadians(60.0 * i);
            assertEquals(Math.cos(expected) * 2.5, v.x, 0.05, "x of index " + i);
            assertEquals(Math.sin(expected) * 2.5, v.z, 0.05, "z of index " + i);
        }
    }
}
