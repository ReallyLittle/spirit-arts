package dev.spiritarts.client.screen;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DescriptionFormatterTest {
    @Test
    void fillsKnownKeepsUnknown() {
        assertEquals("7 and {x}", DescriptionFormatter.fill("{radius} and {x}", Map.of("radius", "7")));
    }

    @Test
    void fillsRepeatedKeys() {
        assertEquals("2 + 2", DescriptionFormatter.fill("{a} + {a}", Map.of("a", "2")));
    }
}
