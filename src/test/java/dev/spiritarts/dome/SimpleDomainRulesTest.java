package dev.spiritarts.dome;

import dev.spiritarts.dome.SimpleDomainRules.Break;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SimpleDomainRulesTest {
    @Test void holds() { assertTrue(SimpleDomainRules.breaks(0.1, true, 50, 10, 120).isEmpty()); }
    @Test void movingBreaks() { assertEquals(Optional.of(Break.MOVED), SimpleDomainRules.breaks(0.4, true, 50, 0, 120)); }
    @Test void jumpingBreaks() { assertEquals(Optional.of(Break.LEFT_GROUND), SimpleDomainRules.breaks(0, false, 50, 0, 120)); }
    @Test void emptySeBreaks() { assertEquals(Optional.of(Break.NO_SE), SimpleDomainRules.breaks(0, true, 0, 0, 120)); }
    @Test void wornDown() { assertEquals(Optional.of(Break.WORN_DOWN), SimpleDomainRules.breaks(0, true, 50, 120, 120)); }
    @Test void refinementShortensHold() {
        assertEquals(120, SimpleDomainRules.maxHold(120, 1f));
        assertEquals(60, SimpleDomainRules.maxHold(120, 2f));
    }

    @Test void canRaiseOnlyWhenFree() {
        assertTrue(SimpleDomainRules.canRaise(true, false, true, false));
        assertFalse(SimpleDomainRules.canRaise(false, false, true, false)); // in the air
        assertFalse(SimpleDomainRules.canRaise(true, true, true, false));   // cooling down
        assertFalse(SimpleDomainRules.canRaise(true, false, false, false)); // no SE
        assertFalse(SimpleDomainRules.canRaise(true, false, true, true));   // paralysed by a sure-hit
    }
}
