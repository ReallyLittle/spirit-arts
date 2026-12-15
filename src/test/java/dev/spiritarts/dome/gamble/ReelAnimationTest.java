package dev.spiritarts.dome.gamble;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReelAnimationTest {
    @Test void reelsStopLeftToRightOnTheirTargets() {
        ReelAnimation a = new ReelAnimation();
        a.start(3, 3, 5);
        for (int i = 0; i < ReelAnimation.STOP_TICKS[0]; i++) a.tick();
        assertFalse(a.spinning(0));
        assertTrue(a.spinning(1));
        assertEquals(3, a.digit(0));
        for (int i = 0; i < 40; i++) a.tick();
        assertFalse(a.spinning(2));
        assertEquals(3, a.digit(1));
        assertEquals(5, a.digit(2));
        assertEquals(0f, a.offset(2, 0f), 1e-6);
    }

    @Test void digitsWrapOneToSeven() {
        ReelAnimation a = new ReelAnimation();
        a.start(7, 1, 2);
        for (int i = 0; i < 9; i++) { a.tick(); for (int r = 0; r < 3; r++) assertTrue(a.digit(r) >= 1 && a.digit(r) <= 7); }
    }
}
