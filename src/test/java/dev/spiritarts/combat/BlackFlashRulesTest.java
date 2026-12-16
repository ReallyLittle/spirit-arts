package dev.spiritarts.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlackFlashRulesTest {
    @Test void windowStartsAtBaseOutsideTheZone() {
        assertEquals(5f, BlackFlashRules.window(0, 5f, 2f, 4));
    }

    @Test void eachBlackFlashInARowWidensTheWindow() {
        assertEquals(7f, BlackFlashRules.window(1, 5f, 2f, 4));
        assertEquals(13f, BlackFlashRules.window(4, 5f, 2f, 4));
    }

    @Test void widthStopsGrowingAtTheCap() {
        assertEquals(13f, BlackFlashRules.window(9, 5f, 2f, 4));
    }

    @Test void onlyHitsAfterFullChargeAndInsideTheWindowCount() {
        assertFalse(BlackFlashRules.inWindow(-0.5f, 5f), "not charged yet");
        assertTrue(BlackFlashRules.inWindow(0f, 5f));
        assertTrue(BlackFlashRules.inWindow(5f, 5f));
        assertFalse(BlackFlashRules.inWindow(5.5f, 5f), "too late");
    }

    @Test void chainIsZeroOutsideTheZoneAndCountsInside() {
        assertEquals(0, BlackFlashRules.chain(false, 3));
        assertEquals(1, BlackFlashRules.chain(true, 0));
        assertEquals(4, BlackFlashRules.chain(true, 3));
    }

    @Test void nextZoneLevelIsTheNewChain() {
        assertEquals(0, BlackFlashRules.amplifierAfter(0), "first Black Flash: chain 1, level 0");
        assertEquals(3, BlackFlashRules.amplifierAfter(3), "fourth in a row: chain 4");
        assertEquals(BlackFlashRules.MAX_CHAIN - 1, BlackFlashRules.amplifierAfter(500));
    }

    @Test void pitchRisesWithTheChainUpToTheCap() {
        assertEquals(1f, BlackFlashRules.pitch(1, 4), 1e-6);
        assertTrue(BlackFlashRules.pitch(3, 4) > BlackFlashRules.pitch(2, 4));
        assertEquals(BlackFlashRules.pitch(4, 4), BlackFlashRules.pitch(8, 4), 1e-6);
    }

    // ---- focus (revision 2)

    @Test void cleanHitsBuildFocusUpToTheTarget() {
        assertEquals(1, BlackFlashRules.addFocus(0, 4));
        assertEquals(4, BlackFlashRules.addFocus(3, 4));
        assertEquals(4, BlackFlashRules.addFocus(4, 4));
    }

    @Test void focusDrainsAfterAQuietSpell() {
        assertEquals(3, BlackFlashRules.decayed(3, 100, 0, 100), "exactly at the limit still counts");
        assertEquals(0, BlackFlashRules.decayed(3, 101, 0, 100));
    }

    @Test void unprimedHitsNeverBlackFlash() {
        assertEquals(BlackFlashRules.Outcome.NONE, BlackFlashRules.resolve(false, true));
        assertEquals(BlackFlashRules.Outcome.NONE, BlackFlashRules.resolve(false, false));
    }

    @Test void primedHitInsideTheWindowIsABlackFlashOutsideItFizzles() {
        assertEquals(BlackFlashRules.Outcome.BLACK_FLASH, BlackFlashRules.resolve(true, true));
        assertEquals(BlackFlashRules.Outcome.FIZZLE, BlackFlashRules.resolve(true, false));
    }
}
