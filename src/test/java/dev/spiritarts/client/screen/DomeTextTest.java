package dev.spiritarts.client.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.spiritarts.network.ClientInfo;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class DomeTextTest {
    private static final ClientInfo.Dome VOID = new ClientInfo.Dome(Identifier.of("spiritarts", "sensory_void"),
            Identifier.of("spiritarts", "icon/dome/sensory_void"), 0.8f, 18, 600, 20, 200f, 1f, 4f);

    private static JsonObject lang() throws Exception {
        try (var in = DomeTextTest.class.getResourceAsStream("/assets/spiritarts/lang/en_us.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void domeDescriptionHasNoLeftoverPlaceholders() throws Exception {
        String desc = lang().get("dome.spiritarts.sensory_void.desc").getAsString();
        String filled = DescriptionFormatter.fill(desc, DomeText.values(VOID, 3000, "G"));
        assertFalse(filled.contains("{"), filled);
        assertTrue(filled.contains("18"));
        assertTrue(filled.contains("30 s"));
        assertTrue(filled.contains("1.3 min"), "Sensory Void burns out for half the usual 2.5 min");
    }

    @Test void metaHasNoLeftoverPlaceholders() throws Exception {
        String meta = lang().get("screen.spiritarts.stats.dome").getAsString();
        assertFalse(DescriptionFormatter.fill(meta, DomeText.values(VOID, 3000, "G")).contains("{"));
    }

    @Test void durations() {
        assertEquals("30 s", DomeText.duration(600));
        assertEquals("2.5 min", DomeText.duration(3000));
        assertEquals("1 min", DomeText.duration(1200));
    }
}
