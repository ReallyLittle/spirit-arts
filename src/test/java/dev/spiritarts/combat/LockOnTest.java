package dev.spiritarts.combat;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LockOnTest {
    private static final Vec3d EYE = Vec3d.ZERO;
    private static final Vec3d LOOK = new Vec3d(1, 0, 0);

    @Test void prefersInCone() {
        // index 0: behind but closer; index 1: ahead but farther
        assertEquals(1, Targeting.lockOn(EYE, LOOK, List.of(new Vec3d(-2, 0, 0), new Vec3d(10, 0, 1))));
    }

    @Test void fallsBackToNearest() {
        assertEquals(1, Targeting.lockOn(EYE, LOOK, List.of(new Vec3d(-9, 0, 0), new Vec3d(0, 0, -3))));
    }

    @Test void noneMeansMinusOne() {
        assertEquals(-1, Targeting.lockOn(EYE, LOOK, List.of()));
    }
}
