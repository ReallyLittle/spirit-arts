package dev.spiritarts.client.screen;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TechniqueScreenLayoutTest {
    @Test
    void layoutCentredAt1080p() {
        TechniqueScreenLayout.Layout l = TechniqueScreenLayout.compute(480, 270);
        assertEquals(256, l.panelW());
        assertEquals(220, l.panelH());
        assertEquals((480 - 256) / 2, l.panelX(), 1);
        int top = l.tabsY(), bottom = l.panelY() + l.panelH();
        assertEquals(270 / 2.0, (top + bottom) / 2.0, 1.0);
    }

    @Test
    void layoutFitsSmallestScreen() {
        TechniqueScreenLayout.Layout l = TechniqueScreenLayout.compute(320, 240);
        assertTrue(l.tabsY() >= 0, "tabs on screen");
        assertTrue(l.panelX() >= 0 && l.panelX() + l.panelW() <= 320, "panel fits horizontally");
        assertTrue(l.panelY() + l.panelH() <= 240, "panel fits vertically");
        assertEquals(5, l.rowY().length);
        for (int y : l.rowY()) {
            assertTrue(y >= l.panelY() && y + TechniqueScreenLayout.ROW_HEIGHT <= l.panelY() + l.panelH(),
                    "row " + y + " inside panel");
        }
        for (int i = 1; i < 5; i++) assertTrue(l.rowY()[i] - l.rowY()[i - 1] >= 18, "rows at least 18 apart");
    }
}
