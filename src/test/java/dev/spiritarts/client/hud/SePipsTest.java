package dev.spiritarts.client.hud;

import org.junit.jupiter.api.Test;

import static dev.spiritarts.client.hud.SePips.Pip.*;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class SePipsTest {
    @Test
    void fullBar() {
        assertArrayEquals(new SePips.Pip[]{FULL, FULL, FULL, FULL, FULL, FULL, FULL, FULL, FULL, FULL},
                SePips.states(1000, 1000));
    }

    @Test
    void halfStep() {
        assertArrayEquals(new SePips.Pip[]{FULL, FULL, FULL, FULL, FULL, HALF, EMPTY, EMPTY, EMPTY, EMPTY},
                SePips.states(550, 1000));
    }

    @Test
    void empty() {
        assertArrayEquals(new SePips.Pip[]{EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY, EMPTY},
                SePips.states(0, 1000));
    }
}
