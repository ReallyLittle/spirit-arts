package dev.spiritarts.dome;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class DomeShapeTest {
    @Test void fullSphereShell() {
        var s = DomeShape.shell(18, -64, 320, 64);
        assertTrue(s.contains(new BlockPos(0, 18, 0)));
        assertTrue(s.contains(new BlockPos(0, -18, 0)));
        assertTrue(s.contains(new BlockPos(18, 0, 0)));
        assertFalse(s.contains(new BlockPos(0, 5, 0)));
        assertFalse(s.contains(new BlockPos(0, -1, 0)));
        assertEquals(s.size(), new HashSet<>(s).size());
    }

    @Test void clippedToWorldHeight() {
        var s = DomeShape.shell(18, -64, 70, 64);
        assertTrue(s.stream().allMatch(p -> p.getY() + 64 <= 70));
    }

    @Test void clippedAtBottom() {
        var s = DomeShape.shell(18, -64, 320, -64);
        assertTrue(s.stream().noneMatch(p -> p.getY() < 0));
    }

    @Test void containsIsASphere() {
        var c = new Vec3d(0, 64, 0);
        assertTrue(DomeShape.contains(c, 18, new Vec3d(5, 64, 5)));
        assertTrue(DomeShape.contains(c, 18, new Vec3d(0, 50, 0)));
        assertFalse(DomeShape.contains(c, 18, new Vec3d(0, 45, 0)));
        assertFalse(DomeShape.contains(c, 18, new Vec3d(19, 64, 0)));
    }
}
