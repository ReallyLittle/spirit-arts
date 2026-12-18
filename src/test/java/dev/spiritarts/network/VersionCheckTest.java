package dev.spiritarts.network;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VersionCheckTest {
    @Test
    void sameVersionJoins() {
        assertNull(VersionCheck.problem("0.3.0", "0.3.0"));
    }

    @Test
    void differentVersionIsTurnedAwayNamingBoth() {
        String msg = VersionCheck.problem("0.3.0", "0.2.0");
        assertNotNull(msg);
        assertTrue(msg.contains("0.3.0") && msg.contains("0.2.0"), msg);
    }

    @Test
    void missingModIsTurnedAwayNamingTheNeededVersion() {
        String msg = VersionCheck.problem("0.3.0", null);
        assertNotNull(msg);
        assertTrue(msg.contains("0.3.0"), msg);
    }
}
