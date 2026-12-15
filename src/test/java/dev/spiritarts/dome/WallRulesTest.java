package dev.spiritarts.dome;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class WallRulesTest {
    @Test void objectsAndSpectatorsIgnored() {
        assertTrue(WallRules.ignores(true, false, false));   // armor stand / dragon
        assertTrue(WallRules.ignores(false, true, false));   // spectator
        assertTrue(WallRules.ignores(false, false, true));   // creative
        assertFalse(WallRules.ignores(false, false, false));
    }

    @Test void projectileCrossingEitherWay() {
        assertTrue(WallRules.crosses(false, true));
        assertTrue(WallRules.crosses(true, false));
        assertFalse(WallRules.crosses(true, true));
    }

    @Test void firstFreeStepsUntilSpace() {
        Optional<Vec3d> spot = WallRules.firstFree(Vec3d.ZERO, new Vec3d(0, 1, 0), 8, p -> p.y >= 3);
        assertEquals(Optional.of(new Vec3d(0, 3, 0)), spot);
    }

    @Test void firstFreeGivesUp() {
        assertTrue(WallRules.firstFree(Vec3d.ZERO, new Vec3d(0, 1, 0), 4, p -> false).isEmpty());
    }

    @Test void knownOwnerWinsOverLookup() {
        assertEquals("leaving", WallRules.owner("leaving", () -> null));
        assertEquals("online", WallRules.owner(null, () -> "online"));
    }
}
