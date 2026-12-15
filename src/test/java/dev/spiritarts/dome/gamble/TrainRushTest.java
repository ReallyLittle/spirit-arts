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
}
