package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DomeCostTest {
    @Test void fullSePaysNoHealth() {
        var c = DomeCost.of(1000, 1000, 0.8f, 4);
        assertEquals(200, c.seAfter(), 1e-3);
        assertEquals(0, c.healthLoss());
    }

    @Test void shortfallPaidInHealth() {
        var c = DomeCost.of(200, 1000, 0.8f, 4);
        assertEquals(0, c.seAfter(), 1e-3);
        assertEquals(15, c.healthLoss());
    }

    @Test void partialPercentRoundsUp() {
        assertEquals(1, DomeCost.of(790, 1000, 0.8f, 4).healthLoss());
    }
}
