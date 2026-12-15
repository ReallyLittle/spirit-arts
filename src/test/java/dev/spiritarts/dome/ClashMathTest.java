package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ClashMathTest {
    @Test void fullSeEqualRefinement() { assertEquals(0.4f, ClashMath.wearPerTick(1f, 1f), 1e-6); }
    @Test void emptySeHalves() { assertEquals(0.2f, ClashMath.wearPerTick(1f, 0f), 1e-6); }
    @Test void refinementScales() { assertEquals(0.36f, ClashMath.wearPerTick(0.9f, 1f), 1e-6); }
}
