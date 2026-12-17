package dev.spiritarts.ability.jackpot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExpressRulesTest {
    @Test void aSecondPressInsideTheWindowSnapsBack() {
        assertEquals(ExpressRules.Press.DASH, ExpressRules.press(false, false));
        assertEquals(ExpressRules.Press.RETURN, ExpressRules.press(true, false));
        assertEquals(ExpressRules.Press.BUSY, ExpressRules.press(true, true));  // still mid-dash
        assertEquals(ExpressRules.Press.BUSY, ExpressRules.press(false, true));
    }

    @Test void theDashCoversTheWholeLineInAFewTicks() {
        assertEquals(0.0, ExpressRules.progress(0), 1e-9);
        assertTrue(ExpressRules.progress(2) > 0.4);
        assertEquals(1.0, ExpressRules.progress(ExpressRules.DASH_TICKS), 1e-9);
        assertEquals(1.0, ExpressRules.progress(ExpressRules.DASH_TICKS + 3), 1e-9);
    }

    @Test void luckResetsTheCooldownAndAWonGambleAlwaysDoes() {
        assertTrue(ExpressRules.lucky(0.1, 0.25, false));
        assertFalse(ExpressRules.lucky(0.3, 0.25, false));
        assertTrue(ExpressRules.lucky(0.99, 0.25, true));
    }
}
