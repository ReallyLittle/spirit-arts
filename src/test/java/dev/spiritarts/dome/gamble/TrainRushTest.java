package dev.spiritarts.dome.gamble;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrainRushTest {
    @Test void startsFarAndMeetsAtImpact() {
        assertEquals(TrainRush.START_DISTANCE, TrainRush.frontDistance(0), 1e-9);
        assertEquals(0.0, TrainRush.frontDistance(TrainRush.IMPACT_TICK), 1e-9);
        assertEquals(0.0, TrainRush.frontDistance(TrainRush.IMPACT_TICK + 5), 1e-9);
    }

    @Test void speedsUpAsItComes() {
        double first = TrainRush.frontDistance(0) - TrainRush.frontDistance(1);
        double last = TrainRush.frontDistance(TrainRush.IMPACT_TICK - 1) - TrainRush.frontDistance(TrainRush.IMPACT_TICK);
        assertTrue(last > first * 3, first + " vs " + last);
    }

    @Test void yawPointsAlongTravel() {
        assertEquals(0f, TrainRush.yawFacing(0, 1), 1e-4);      // +Z
        assertEquals(90f, Math.abs(TrainRush.yawFacing(-1, 0)), 1e-4);
    }

    @Test void takesAtLeastASecondToArrive() { assertTrue(TrainRush.IMPACT_TICK >= 20); }

    @Test void hitsWhatIsInsideTheCarBody() {
        // nose 5 blocks out: the car spans 5..12 along its side of the line
        assertTrue(TrainRush.inCar(5, 8, 0.5, 1.0));
        assertTrue(TrainRush.inCar(5, 5.1, -1.2, 0.0));
        assertFalse(TrainRush.inCar(5, 3.0, 0, 1.0));   // ahead of the nose
        assertFalse(TrainRush.inCar(5, 13.0, 0, 1.0));  // behind the car
        assertFalse(TrainRush.inCar(5, 8, 2.5, 1.0));   // beside it
        assertFalse(TrainRush.inCar(5, 8, 0, 4.0));     // above it
    }
}
