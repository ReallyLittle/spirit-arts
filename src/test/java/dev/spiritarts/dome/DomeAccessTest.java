package dev.spiritarts.dome;

import dev.spiritarts.dome.DomeAccess.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DomeAccessTest {
    @Test void lockedFirst() { assertEquals(State.LOCKED, DomeAccess.state(false, 0, false, false, 1f, .8f)); }
    @Test void burnoutBeatsReady() { assertEquals(State.BURNOUT, DomeAccess.state(true, 10, false, false, 1f, .8f)); }
    @Test void activeShown() { assertEquals(State.ACTIVE, DomeAccess.state(true, 0, true, false, 1f, .8f)); }
    @Test void windupShown() { assertEquals(State.WINDUP, DomeAccess.state(true, 0, false, true, 1f, .8f)); }
    @Test void backlashWhenShort() { assertEquals(State.BACKLASH, DomeAccess.state(true, 0, false, false, .5f, .8f)); }
    @Test void readyWhenEnough() { assertEquals(State.READY, DomeAccess.state(true, 0, false, false, .8f, .8f)); }
}
