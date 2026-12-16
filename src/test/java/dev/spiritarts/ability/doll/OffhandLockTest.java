package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.doll.OffhandLock.Action;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** fix(offEmpty, offIsWanted, offIsOther, offCount, mainIsLocked): the wanted item is the hammer or the doll. */
class OffhandLockTest {
    @Test void theWantedItemStays() { assertEquals(Action.KEEP, OffhandLock.fix(false, true, false, 1, false)); }
    @Test void emptyOffhandGetsItBack() { assertEquals(Action.REPLACE, OffhandLock.fix(true, false, false, 0, false)); }
    @Test void aShieldIsMovedOut() { assertEquals(Action.MOVE_OUT, OffhandLock.fix(false, false, false, 1, false)); }
    @Test void stackedCopiesBecomeOne() { assertEquals(Action.REPLACE, OffhandLock.fix(false, true, false, 2, false)); }
    @Test void swappedHandsAreSwappedBack() { assertEquals(Action.SWAP_BACK, OffhandLock.fix(false, false, false, 1, true)); }
    @Test void swappedIntoAnEmptyOffhandToo() { assertEquals(Action.SWAP_BACK, OffhandLock.fix(true, false, false, 0, true)); }
    @Test void theStashedItemIsReplacedNotMovedOut() {
        assertEquals(Action.REPLACE, OffhandLock.fix(false, false, true, 1, false), "a doll left in the offhand after swapping to the hammer");
    }

    // ---- abilities follow the offhand

    private static final List<Boolean> HAMMER_OUT = List.of(true, true, false);  // flick, burst, resonance
    private static final List<Boolean> DOLL_OUT = List.of(false, false, true);

    @Test void cycleSkipsWhatTheOffhandCantDo() {
        assertEquals(1, OffhandLock.nextUsable(0, HAMMER_OUT));
        assertEquals(0, OffhandLock.nextUsable(1, HAMMER_OUT), "wraps around past the doll's ability");
        assertEquals(2, OffhandLock.nextUsable(2, DOLL_OUT), "only one usable: stays put");
    }

    @Test void swappingSnapsToTheFirstUsable() {
        assertEquals(2, OffhandLock.firstUsable(DOLL_OUT));
        assertEquals(0, OffhandLock.firstUsable(HAMMER_OUT));
        assertEquals(0, OffhandLock.firstUsable(List.of(false, false)), "nothing usable: harmless 0");
    }

    @Test void anAbilityWithNoRequirementIsAlwaysUsable() {
        assertTrue(OffhandLock.usable(null, "spiritarts:hammer"));
        assertTrue(OffhandLock.usable("spiritarts:hammer", "spiritarts:hammer"));
        assertFalse(OffhandLock.usable("spiritarts:straw_doll", "spiritarts:hammer"));
    }
}
