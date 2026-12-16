package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LingerTest {
    @Test void oneTickPerOneAndAHalf() { assertEquals(40, Linger.ticks(60)); assertEquals(0, Linger.ticks(1)); }
    @Test void cappedAtTwentySeconds() { assertEquals(400, Linger.ticks(900)); }
    @Test void sensoryVoidLingersOneSecondPerOneAndAHalf() { assertEquals(400, Linger.ticks(600, 400, 1.5)); assertEquals(200, Linger.ticks(300, 400, 1.5)); }
}
