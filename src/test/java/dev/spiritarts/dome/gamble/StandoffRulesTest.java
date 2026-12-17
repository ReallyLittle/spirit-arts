package dev.spiritarts.dome.gamble;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StandoffRulesTest {
    @Test void playersStandFourteenBlocksApartFacingEachOther() {
        StandoffRules.Spot c = StandoffRules.casterSpot(), t = StandoffRules.targetSpot();
        assertEquals(14.0, t.x() - c.x(), 1e-9);
        assertEquals(0.0, c.z(), 1e-9);
        assertEquals(-90f, c.yaw(), 1e-6); // looking towards +x, at the target
        assertEquals(90f, t.yaw(), 1e-6);  // looking towards -x, at the caster
    }

    @Test void fiveMissesIsABust() {
        assertFalse(StandoffRules.bustAfter(4, false));
        assertTrue(StandoffRules.bustAfter(5, false));
        assertFalse(StandoffRules.bustAfter(5, true));
    }

    @Test void driftBeyondAThirdOfABlockIsPulledBack() {
        assertFalse(StandoffRules.drifted(0.2, 0, 0.1));
        assertTrue(StandoffRules.drifted(0.3, 0.1, 0.1));
    }

    @Test void trainsLoopEndToEndInOppositeDirections() {
        double h = StandoffRules.TRAIN_HALF_RUN, v = StandoffRules.TRAIN_SPEED;
        assertEquals(-h, StandoffRules.trainX(0, true), 1e-9);
        assertEquals(h, StandoffRules.trainX(0, false), 1e-9);
        double t = 0.5;
        assertEquals(-h + v * t, StandoffRules.trainX(t, true), 1e-9);
        assertEquals(h - v * t, StandoffRules.trainX(t, false), 1e-9);
        for (double s = 0; s < 30; s += 0.37) {
            double x = StandoffRules.trainX(s, true);
            assertTrue(x >= -h && x < h);
        }
    }
}
