package dev.spiritarts.dome.gamble;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeverRulesTest {
    @Test void lastsTheSongsLength() { assertEquals(251 * 20, FeverRules.JACKPOT_TICKS); }
    @Test void onlyAOneShotKills() {
        assertTrue(FeverRules.survives(19.9f, 20f));
        assertFalse(FeverRules.survives(20f, 20f));
    }
    @Test void oddRaisesOddsEvenSpeedsUp() {
        assertEquals(FeverRules.Mode.HIGHER_ODDS, FeverRules.after(3));
        assertEquals(FeverRules.Mode.FASTER_SPINS, FeverRules.after(6));
    }
    @Test void fasterSpinsHalveTheInterval() {
        assertEquals(40, FeverRules.spinInterval(80, FeverRules.Mode.FASTER_SPINS));
        assertEquals(80, FeverRules.spinInterval(80, FeverRules.Mode.HIGHER_ODDS));
    }
}
