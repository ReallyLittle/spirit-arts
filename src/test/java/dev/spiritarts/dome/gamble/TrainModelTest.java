package dev.spiritarts.dome.gamble;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TrainModelTest {
    @Test void everyPartSitsInsideTheCarAndBehindItsNose() {
        assertFalse(TrainModel.CAR.isEmpty());
        for (TrainModel.Part p : TrainModel.CAR) {
            assertTrue(p.block().startsWith("minecraft:"), p.block());
            assertTrue(p.ox() >= -1.5f && p.ox() + p.sx() <= 1.5f, p.block());
            assertTrue(p.oz() >= -7.1f && p.oz() + p.sz() <= 0.1f, p.block());
            assertTrue(p.sx() > 0 && p.sy() > 0 && p.sz() > 0, p.block());
        }
    }

    @Test void hasHeadlightsAndShutterDoors() {
        assertTrue(TrainModel.CAR.stream().anyMatch(TrainModel.Part::glow));
        assertTrue(TrainModel.CAR.stream().anyMatch(p -> p.block().equals("minecraft:iron_block")));
    }
}
