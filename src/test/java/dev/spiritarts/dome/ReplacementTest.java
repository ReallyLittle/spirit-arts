package dev.spiritarts.dome;

import dev.spiritarts.dome.Replacement.Action;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReplacementTest {
    @Test void airPlaces() { assertEquals(Action.PLACE, Replacement.decide(true, true, false, false)); }
    @Test void plantsAndSnowPlace() { assertEquals(Action.PLACE, Replacement.decide(false, true, false, false)); }
    @Test void waterAndLavaPlace() { assertEquals(Action.PLACE, Replacement.decide(false, false, true, false)); }
    @Test void stoneProtected() { assertEquals(Action.PROTECT, Replacement.decide(false, false, false, false)); }
    @Test void chestProtected() { assertEquals(Action.PROTECT, Replacement.decide(false, true, false, true)); }
}
