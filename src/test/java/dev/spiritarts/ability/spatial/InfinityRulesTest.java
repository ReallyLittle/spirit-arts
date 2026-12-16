package dev.spiritarts.ability.spatial;

import dev.spiritarts.ability.spatial.InfinityRules.Kind;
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

    @Test void neverCrossesTheShell() {
        // Whatever the speed, after scaling a projectile can't land inside the shell.
        assertFalse(InfinityRules.holds(1.0, 1.1));
        assertTrue(InfinityRules.holds(1.2, 1.1));
    }
}
