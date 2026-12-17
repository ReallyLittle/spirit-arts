package dev.spiritarts.dome.gamble;

import dev.spiritarts.dome.gamble.GambleMachine.Colour;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GambleOddsTest {
    @Test void firstGreenSpinIsBase() { assertEquals(0.015, GambleOdds.chance(0, Colour.GREEN, 0, false, 0), 1e-9); }
    @Test void risesEachSpin() { assertEquals(0.065, GambleOdds.chance(2, Colour.GREEN, 0, false, 0), 1e-9); }
    @Test void colourAndStacksAndOddBonus() {
        assertEquals(0.015 + 0.15 + 0.06 + 0.10, GambleOdds.chance(0, Colour.GOLD, 2, true, 0), 1e-9);
        assertEquals(0.065, GambleOdds.chance(0, Colour.RED, 0, false, 0), 1e-9);
    }
    @Test void stacksCappedAtFive() { assertEquals(0.015 + 0.15, GambleOdds.chance(0, Colour.GREEN, 9, false, 0), 1e-9); }
    @Test void rainbowGuaranteed() { assertTrue(GambleOdds.chance(0, Colour.RAINBOW, 0, false, 0) >= 1); }
    @Test void noSpinIsGuaranteed() { assertTrue(GambleOdds.chance(30, Colour.GREEN, 0, false, 0) < 1); }
    @Test void fourConsecutiveGuaranteed() {
        assertTrue(GambleOdds.chance(0, Colour.GREEN, 0, false, 4) >= 1);
        assertTrue(GambleOdds.chance(0, Colour.GREEN, 0, false, 3) < 1);
    }
}
