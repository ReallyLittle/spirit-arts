package dev.spiritarts.ability.vessel;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;

class VesselRulesTest {
    @Test void onlyAVesselCanEat() {
        assertEquals(VesselRules.Eat.NOT_VESSEL, VesselRules.eat(false, 0));
        assertEquals(VesselRules.Eat.OK, VesselRules.eat(true, 0));
    }

    @Test void cannotEatPastTwenty() {
        assertEquals(VesselRules.Eat.FULL, VesselRules.eat(true, 20));
        assertEquals(VesselRules.Eat.OK, VesselRules.eat(true, 19));
    }

    @Test void nextUnlockSkipsWhatYouHave() {
        List<Integer> needs = List.of(1, 4, 8, 12, 16);
        assertEquals(OptionalInt.of(8), VesselRules.nextUnlock(4, needs));
        assertEquals(OptionalInt.empty(), VesselRules.nextUnlock(16, needs));
        assertTrue(VesselRules.unlocked(4, 4));
        assertFalse(VesselRules.unlocked(3, 4));
    }

    @Test void worldHoldsTwentyAtMost() {
        assertTrue(VesselRules.canCreate(19));
        assertFalse(VesselRules.canCreate(20));
    }

    @Test void vesselDoublesTheWindow() {
        assertEquals(6f, VesselRules.blackFlashWindow(3f, true), 1e-6);
        assertEquals(3f, VesselRules.blackFlashWindow(3f, false), 1e-6);
    }

    @Test void lostFingersReturnToThePool() {
        FingerCount c = new FingerCount(20);
        assertFalse(c.tryCreate());
        c.lost();
        assertTrue(c.tryCreate());
        assertEquals(20, c.existing());
        FingerCount empty = new FingerCount(0);
        empty.lost();
        assertEquals(0, empty.existing());
    }

    @Test void cleaveCutsHarderIntoTougherTargets() {
        assertEquals(11f, VesselRules.cleaveDamage(20f, 6f, 0.25f, 30f), 1e-5);
        assertEquals(31f, VesselRules.cleaveDamage(100f, 6f, 0.25f, 30f), 1e-5);   // +25 of 100
        assertEquals(36f, VesselRules.cleaveDamage(300f, 6f, 0.25f, 30f), 1e-5);   // the bonus caps at 30
    }

    @Test void dismantleSlicesSoftBlocksOnly() {
        assertTrue(VesselRules.slices(2.0f, 3.0f));
        assertFalse(VesselRules.slices(50f, 3.0f));   // obsidian
        assertFalse(VesselRules.slices(-1f, 3.0f));   // bedrock
    }

    @Test void healingNeedsFourFingersAndAWound() {
        assertTrue(VesselRules.heals(4, 10f, 20f, 50f, 10f));
        assertFalse(VesselRules.heals(3, 10f, 20f, 50f, 10f));
        assertFalse(VesselRules.heals(4, 20f, 20f, 50f, 10f));
        assertFalse(VesselRules.heals(4, 10f, 20f, 5f, 10f));
    }
}
