package dev.spiritarts.client.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TechniqueScreenLayoutTest {
    @Test
    void windowCentredAt1080p() {
        TechniqueScreenLayout.Layout l = TechniqueScreenLayout.compute(480, 270);
        assertEquals((480 - 176) / 2, l.left());
        assertEquals((270 - 182) / 2, l.top());
    }

    /** Title above, window, and the button below must all be on screen at the smallest scaled size. */
    @Test
    void everythingFitsSmallestScreen() {
        TechniqueScreenLayout.Layout l = TechniqueScreenLayout.compute(320, 240);
        assertTrue(l.titleY() >= 2, "title not cut off at the top: " + l.titleY());
        assertTrue(l.buttonY() + 20 <= 240, "button on screen");
        assertTrue(l.left() - 40 >= 0 && l.left() + 176 + 40 <= 320, "arrows on screen");
        assertTrue(l.titleY() + 9 <= l.top(), "title clear of the window");
    }

    @Test
    void scrollThumbTravelsTheTrack() {
        TechniqueScreenLayout.Layout l = TechniqueScreenLayout.compute(480, 270);
        assertEquals(l.top() + 36, l.thumbY(0, 100));
        assertEquals(l.top() + 36 + 105, l.thumbY(100, 100));
        assertEquals(l.top() + 36, l.thumbY(0, 0), "nothing to scroll: thumb rests at the top");
    }
}
