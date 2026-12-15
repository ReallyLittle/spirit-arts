package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClashSetupTest {
    @Test void nestedIsIntersection() {
        UUID a = UUID.randomUUID(), b = UUID.randomUUID(), c = UUID.randomUUID(), dd = UUID.randomUUID(), o = UUID.randomUUID();
        assertEquals(Set.of(b, c, o), ClashSetup.nestedTrapped(Set.of(a, b, c), Set.of(b, c, dd), o));
    }

    @Test void partnerByOverlap() {
        assertTrue(ClashSetup.overlaps(30, 18, 18));
        assertFalse(ClashSetup.overlaps(40, 18, 18));
    }
}
