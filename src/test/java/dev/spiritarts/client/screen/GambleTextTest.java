package dev.spiritarts.client.screen;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.spiritarts.network.ClientInfo;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class GambleTextTest {
    private static JsonObject lang() throws Exception {
        try (var in = GambleTextTest.class.getResourceAsStream("/assets/spiritarts/lang/en_us.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test void domeDescriptionFillsEveryPlaceholder() throws Exception {
        ClientInfo.Dome d = new ClientInfo.Dome(Identifier.of("spiritarts", "idle_death_gamble"),
                Identifier.of("spiritarts", "icon/dome/idle_death_gamble"), 0.8f, 18, 600, 20, 200f, 1f, 4f);
        String filled = DescriptionFormatter.fill(lang().get("dome.spiritarts.idle_death_gamble.desc").getAsString(),
                DomeText.values(d, 3000, "G"));
        assertFalse(filled.contains("{"), filled);
    }

    @Test void everyEffectAndRiichiHasText() throws Exception {
        JsonObject l = lang();
        for (var e : dev.spiritarts.dome.gamble.GambleMachine.Effect.values())
            assertTrue(l.has("hud.spiritarts.gamble.effect." + e.name().toLowerCase()), e.name());
        for (var r : dev.spiritarts.dome.gamble.GambleMachine.Riichi.values())
            if (r != dev.spiritarts.dome.gamble.GambleMachine.Riichi.NONE)
                assertTrue(l.has("hud.spiritarts.gamble.riichi." + r.name().toLowerCase()), r.name());
    }
}
