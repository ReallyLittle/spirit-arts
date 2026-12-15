package dev.spiritarts.energy;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SpiritDataBasicsTest {
    /** Changing max_se in basics.json reaches players who already exist. */
    @Test
    void applyBasicsUpdatesMaxAndClampsCurrent() {
        SpiritData data = new SpiritData(900, 1000, SpiritData.NO_TECHNIQUE, 0, Map.of());
        data.setMaxSe(600);
        assertEquals(600, data.maxSe());
        assertEquals(600, data.currentSe());
        data.setMaxSe(1200);
        assertEquals(1200, data.maxSe());
        assertEquals(600, data.currentSe(), "raising the cap doesn't refill");
    }
}
