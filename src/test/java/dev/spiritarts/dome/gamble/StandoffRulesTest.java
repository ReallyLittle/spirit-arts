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

    @Test void eachLaneIsAnEndlessTrainOfCarsBackToBack() {
        double h = StandoffRules.TRAIN_HALF_RUN, car = StandoffRules.CAR_LENGTH;
        for (double t = 0; t < 10; t += 0.13) {
            for (boolean forward : new boolean[]{true, false}) {
                double[] noses = StandoffRules.carNoses(t, forward);
                assertTrue(noses.length >= (int) (2 * h / car) - 1, "lane always full");
                for (int i = 0; i < noses.length; i++) {
                    assertTrue(noses[i] >= -h && noses[i] <= h);
                    if (i > 0) assertEquals(car, Math.abs(noses[i] - noses[i - 1]), 1e-9);
                }
            }
        }
    }

    @Test void theTrainsMoveOppositeWays() {
        double dt = 0.01, v = StandoffRules.TRAIN_SPEED;
        assertEquals(v * dt, StandoffRules.carNoses(dt, true)[0] - StandoffRules.carNoses(0, true)[0], 1e-9);
        assertEquals(-v * dt, StandoffRules.carNoses(dt, false)[0] - StandoffRules.carNoses(0, false)[0], 1e-9);
    }
}
