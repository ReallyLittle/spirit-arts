package dev.spiritarts.dome;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LingerTest {
    @Test void oneTickPerThree() { assertEquals(20, Linger.ticks(60)); assertEquals(0, Linger.ticks(2)); }
    @Test void cappedAtTenSeconds() { assertEquals(200, Linger.ticks(600)); }
}
