package dev.spiritarts.ability.spatial;

import dev.spiritarts.ability.spatial.InfinityRules.Kind;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InfinityRulesTest {
    @Test void blocksOnlyAttacks() {
        assertTrue(InfinityRules.blocks(Kind.MELEE, false, false, 100f, 5f));
        assertTrue(InfinityRules.blocks(Kind.PROJECTILE, false, false, 100f, 5f));
        assertFalse(InfinityRules.blocks(Kind.WORLD, false, false, 100f, 5f));
        assertFalse(InfinityRules.blocks(Kind.SURE_HIT, false, false, 100f, 5f));
    }

    @Test void purpleGetsThrough() {
        assertFalse(InfinityRules.blocks(Kind.ERASE, false, false, 1000f, 28f));
    }

    @Test void simpleDomainGetsThrough() {
        assertFalse(InfinityRules.blocks(Kind.MELEE, true, false, 100f, 5f));
    }

    @Test void strainedGetsThrough() {
        assertFalse(InfinityRules.blocks(Kind.PROJECTILE, false, true, 100f, 5f));
    }

    @Test void drySeGetsThrough() {
        assertEquals(18f, InfinityRules.stopCost(5f), 1e-4);
        assertFalse(InfinityRules.blocks(Kind.MELEE, false, false, 10f, 5f));
        assertTrue(InfinityRules.blocks(Kind.MELEE, false, false, 18f, 5f));
    }

    @Test void slowFactorZeroAtShell() {
        assertEquals(0.0, InfinityRules.slowFactor(1.1, 5.0, 1.1), 1e-9);
        assertEquals(0.0, InfinityRules.slowFactor(0.5, 5.0, 1.1), 1e-9);
    }

    @Test void slowFactorFallsTowardShell() {
        double prev = InfinityRules.slowFactor(5.0, 5.0, 1.1);
        assertTrue(prev > 0.5);
        for (double d = 4.8; d > 1.1; d -= 0.2) {
            double f = InfinityRules.slowFactor(d, 5.0, 1.1);
            assertTrue(f < prev, "slower closer in at " + d);
            prev = f;
        }
    }

    private static Vec3d body(double x, Vec3d vel) {
        return InfinityRules.bodyVelocity(Vec3d.ZERO, new Vec3d(x, 0, 0), 0.3, 0, 1.8, 0, 1.8, vel, 5.0, 1.1);
    }

    @Test void bodiesStopAtTheShell() {
        Vec3d v = body(1.4, new Vec3d(-0.3, 0, 0)); // surface exactly at the shell, walking in
        assertEquals(0.0, v.x, 1e-9);
    }

    @Test void bodiesSlowOnTheWayIn() {
        double far = body(4.0, new Vec3d(-0.3, 0, 0)).x;
        double near = body(2.0, new Vec3d(-0.3, 0, 0)).x;
        assertTrue(far < 0 && near < 0 && near > far, "inward speed shrinks closer in");
    }

    @Test void walkingAwayIsFree() {
        assertEquals(0.3, body(1.4, new Vec3d(0.3, 0, 0)).x, 1e-9);
    }

    @Test void insideTheShellIsPushedOut() {
        assertTrue(body(0.8, Vec3d.ZERO).x > 0);
    }

    @Test void farAndAboveAreUntouched() {
        Vec3d vel = new Vec3d(-0.3, 0, 0);
        assertEquals(vel, body(6.0, vel));
        assertEquals(vel, InfinityRules.bodyVelocity(Vec3d.ZERO, new Vec3d(1, 3, 0), 0.3, 0, 1.8, 3, 4.8, vel, 5.0, 1.1));
    }

    @Test void neverCrossesTheShell() {
        // Whatever the speed, after scaling a projectile can't land inside the shell.
        assertFalse(InfinityRules.holds(1.0, 1.1));
        assertTrue(InfinityRules.holds(1.2, 1.1));
    }
}
