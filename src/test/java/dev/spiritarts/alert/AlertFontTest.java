package dev.spiritarts.alert;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** The alert font must cover everything a card can show, or the card would print missing-glyph boxes. */
class AlertFontTest {
    static final int CELL_W = 8, CELL_H = 10;
    static final String REQUIRED = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789:._-'/";

    private static JsonObject font() throws Exception {
        try (InputStream in = AlertFontTest.class.getResourceAsStream("/assets/spiritarts/font/alert.json")) {
            assertNotNull(in, "font/alert.json exists");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject provider(JsonObject font, String type) {
        for (var p : font.getAsJsonArray("providers")) {
            if (p.getAsJsonObject().get("type").getAsString().equals(type)) return p.getAsJsonObject();
        }
        return null;
    }

    @Test
    void everyCardCharacterHasAGlyph() throws Exception {
        JsonObject bitmap = provider(font(), "bitmap");
        assertNotNull(bitmap);
        JsonArray rows = bitmap.getAsJsonArray("chars");
        StringBuilder all = new StringBuilder();
        int width = rows.get(0).getAsString().length();
        for (var r : rows) {
            assertEquals(width, r.getAsString().length(), "every chars row is the same length");
            all.append(r.getAsString());
        }
        for (char ch : REQUIRED.toCharArray()) assertTrue(all.indexOf(String.valueOf(ch)) >= 0, "glyph for " + ch);

        try (InputStream in = AlertFontTest.class.getResourceAsStream("/assets/spiritarts/textures/font/alert.png")) {
            assertNotNull(in, "textures/font/alert.png exists");
            BufferedImage img = ImageIO.read(in);
            assertEquals(width * CELL_W, img.getWidth());
            assertEquals(rows.size() * CELL_H, img.getHeight());
            for (int row = 0; row < rows.size(); row++) {
                String line = rows.get(row).getAsString();
                for (int col = 0; col < line.length(); col++) {
                    char ch = line.charAt(col);
                    if (ch == '\u0000') continue;
                    assertTrue(hasInk(img, col * CELL_W, row * CELL_H), "glyph " + ch + " is drawn");
                }
            }
        }
    }

    @Test
    void spaceAndFallbackExist() throws Exception {
        JsonObject font = font();
        JsonObject space = provider(font, "space");
        assertNotNull(space);
        assertTrue(space.getAsJsonObject("advances").has(" "));
        JsonObject ref = provider(font, "reference");
        assertNotNull(ref, "other characters fall back to the vanilla font");
        assertEquals("minecraft:default", ref.get("id").getAsString());
    }

    private static boolean hasInk(BufferedImage img, int x0, int y0) {
        for (int y = y0; y < y0 + CELL_H; y++) for (int x = x0; x < x0 + CELL_W; x++) {
            if ((img.getRGB(x, y) >>> 24) != 0) return true;
        }
        return false;
    }
}
