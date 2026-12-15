package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.doll.OffhandLock.Action;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OffhandLockTest {
    @Test void aSingleDollStays() { assertEquals(Action.KEEP, OffhandLock.fix(false, true, 1, false)); }
    @Test void emptyOffhandGetsTheDollBack() { assertEquals(Action.REPLACE, OffhandLock.fix(true, false, 0, false)); }
    @Test void aShieldIsMovedOut() { assertEquals(Action.MOVE_OUT, OffhandLock.fix(false, false, 1, false)); }
    @Test void stackedDollsBecomeOne() { assertEquals(Action.REPLACE, OffhandLock.fix(false, true, 2, false)); }
    @Test void swappedHandsAreSwappedBack() { assertEquals(Action.SWAP_BACK, OffhandLock.fix(false, false, 1, true)); }
    @Test void swappedIntoAnEmptyOffhandToo() { assertEquals(Action.SWAP_BACK, OffhandLock.fix(true, false, 0, true)); }
}
