package dev.spiritarts.ability.spatial;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PurpleCostTest {
    @Test void costsMostOfAFullBar() {
        assertEquals(900f, PurpleCost.of(1000f, 0.9, 300f), 1e-4);
    }

    @Test void neverCheaperThanTheFlatCost() {
        assertEquals(300f, PurpleCost.of(200f, 0.9, 300f), 1e-4);
    }
}
