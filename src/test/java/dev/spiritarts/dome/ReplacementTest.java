package dev.spiritarts.dome;

import dev.spiritarts.dome.Replacement.Action;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** decide(isAir, replaceable, hasCollision, hasBlockEntity) */
class ReplacementTest {
    @Test void airPlaces() { assertEquals(Action.PLACE, Replacement.decide(true, true, false, false)); }
    @Test void plantsAndSnowPlace() { assertEquals(Action.PLACE, Replacement.decide(false, true, false, false)); }
    @Test void waterAndLavaPlace() { assertEquals(Action.PLACE, Replacement.decide(false, true, false, false)); }
    @Test void stoneProtected() { assertEquals(Action.PROTECT, Replacement.decide(false, false, true, false)); }
    @Test void chestProtected() { assertEquals(Action.PROTECT, Replacement.decide(false, true, false, true)); }
    /** Waterlogged stairs, slabs, fences: solid, so they stay — the water in them is not a reason to replace them. */
    @Test void waterloggedSolidProtected() { assertEquals(Action.PROTECT, Replacement.decide(false, false, true, false)); }
    /** Flowers, torches, rails, crops: nothing to stop an arrow, so a barrier goes in their place (restored later). */
    @Test void noCollisionPlaces() { assertEquals(Action.PLACE, Replacement.decide(false, false, false, false)); }
}
