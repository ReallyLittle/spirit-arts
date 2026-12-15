package dev.spiritarts.combat;

import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SimpleDomainCircleTest {
    @Test void insideCircle() { assertTrue(SimpleDomain.inside(Vec3d.ZERO, 2.5, new Vec3d(2, 0, 0))); }
    @Test void outsideCircle() { assertFalse(SimpleDomain.inside(Vec3d.ZERO, 2.5, new Vec3d(3, 0, 0))); }
    @Test void tooHigh() { assertFalse(SimpleDomain.inside(Vec3d.ZERO, 2.5, new Vec3d(0, 3, 0))); }
}
