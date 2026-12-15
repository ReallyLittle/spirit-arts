package dev.spiritarts.client.hud;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HudLayoutTest {
    @Test
    void pipsAboveHunger() {
        HudLayout.Layout l = HudLayout.compute(480, 270, false, 0, false);
        assertEquals(270 - 49, l.pipsY());
        assertEquals(480 / 2 + 91, l.pipsX() + HudLayout.PIPS_W, "right-aligned with the hunger bar");
    }

    @Test
    void airPushesUp() {
        assertEquals(270 - 59, HudLayout.compute(480, 270, true, 0, false).pipsY());
    }

    /** Vanilla draws mount hearts where hunger was, so the first mount row costs nothing extra. */
    @Test
    void mountPushesUp() {
        assertEquals(270 - 49, HudLayout.compute(480, 270, false, 1, true).pipsY());
        assertEquals(270 - 59, HudLayout.compute(480, 270, false, 2, true).pipsY());
    }

    @Test
    void creativeDropsToHungerRow() {
        assertEquals(270 - 39, HudLayout.compute(480, 270, false, 0, true).pipsY());
    }

    @Test
    void nothingOverlapsAtSmallest() {
        HudLayout.Layout l = HudLayout.compute(320, 240, true, 3, true);
        int[] pips = {l.pipsX(), l.pipsY(), HudLayout.PIPS_W, 9};
        int[] slots = {l.slotsX(), l.slotsY() - 2, 3 * 22, 24}; // selected slot rises 2px
        int[] dome = {l.domeX(), l.domeY(), 16, 16};
        assertFalse(overlap(pips, slots));
        assertFalse(overlap(pips, dome));
        assertFalse(overlap(slots, dome));
        for (int[] r : new int[][]{pips, slots, dome}) {
            assertTrue(r[0] >= 0 && r[1] >= 0 && r[0] + r[2] <= 320 && r[1] + r[3] <= 240, "on screen");
        }
        assertTrue(l.pipsY() <= 240 - 49);
    }

    private static boolean overlap(int[] a, int[] b) {
        return a[0] < b[0] + b[2] && b[0] < a[0] + a[2] && a[1] < b[1] + b[3] && b[1] < a[1] + a[3];
    }
}
