package dev.spiritarts.alert;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AlertAnimationTest {
    @Test
    void fadesIn() {
        assertEquals(0f, AlertAnimation.alpha(0), 1e-6);
        float mid = AlertAnimation.alpha(AlertAnimation.FADE_IN_MS / 2);
        assertTrue(mid > 0f && mid < 1f);
    }

    @Test
    void holdsFullyVisible() {
        assertEquals(1f, AlertAnimation.alpha(AlertAnimation.FADE_IN_MS), 1e-6);
        assertEquals(1f, AlertAnimation.alpha(AlertAnimation.FADE_OUT_AT_MS), 1e-6);
    }

    @Test
    void fadesOutAndEnds() {
        float mid = AlertAnimation.alpha(AlertAnimation.FADE_OUT_AT_MS + AlertAnimation.FADE_OUT_MS / 2);
        assertTrue(mid > 0f && mid < 1f);
        assertEquals(0f, AlertAnimation.alpha(AlertAnimation.TOTAL_MS), 1e-6);
        assertTrue(AlertAnimation.finished(AlertAnimation.TOTAL_MS));
        assertFalse(AlertAnimation.finished(AlertAnimation.TOTAL_MS - 1));
    }
}
