package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CloseReasonTest {
    @Test void casterEventsMap() {
        assertEquals(CloseReason.CASTER_DOWN, CloseReason.forCasterEvent(CloseReason.Event.DIED));
        assertEquals(CloseReason.CASTER_LEFT, CloseReason.forCasterEvent(CloseReason.Event.DISCONNECTED));
        assertEquals(CloseReason.CASTER_LEFT, CloseReason.forCasterEvent(CloseReason.Event.CHANGED_DIMENSION));
    }

    @Test void serverStopHasNoBurnout() {
        assertFalse(CloseReason.SERVER_STOP.startsBurnout());
        assertTrue(CloseReason.TIMEOUT.startsBurnout());
        assertTrue(CloseReason.LOST_CLASH.startsBurnout());
    }
}
