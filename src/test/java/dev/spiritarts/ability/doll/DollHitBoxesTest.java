package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.doll.DollRules.BodyPart;
import net.minecraft.util.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DollHitBoxesTest {
    private static final Vec3d INTO_FRONT = new Vec3d(0, 0, -1); // looking at the doll's front from +z

    private static BodyPart partAt(double x, double y, Vec3d dir) {
        Vec3d origin = new Vec3d(x, y, 8).subtract(dir.multiply(40));
        return DollHitBoxes.raycast(origin, dir).orElseThrow().part();
    }

    @Test void frontShotsHitThePartYouAimAt() {
        assertEquals(BodyPart.HEAD, partAt(8, 13, INTO_FRONT));
        assertEquals(BodyPart.TORSO, partAt(8, 8, INTO_FRONT));
        assertEquals(BodyPart.ARM, partAt(3, 9.2, INTO_FRONT));
        assertEquals(BodyPart.ARM, partAt(13, 9.2, INTO_FRONT));
        assertEquals(BodyPart.LEG, partAt(7, 3, INTO_FRONT));
    }

    @Test void theBackCountsToo() {
        assertEquals(BodyPart.TORSO, partAt(8, 8, new Vec3d(0, 0, 1)));
    }

    @Test void theHitIsOnTheNearSurface() {
        var hit = DollHitBoxes.raycast(new Vec3d(8, 8, 40), INTO_FRONT).orElseThrow();
        assertEquals(9.5, hit.point().z, 1e-6); // front of the body
    }

    @Test void missingTheDollHitsNothing() {
        assertTrue(DollHitBoxes.raycast(new Vec3d(1, 14, 40), INTO_FRONT).isEmpty());
        assertTrue(DollHitBoxes.raycast(new Vec3d(8, 3, 40), INTO_FRONT).isEmpty()); // between the legs
    }
}
