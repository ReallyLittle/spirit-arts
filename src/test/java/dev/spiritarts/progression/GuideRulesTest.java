package dev.spiritarts.progression;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GuideRulesTest {
    @Test void aHintShowsOnlyTheFirstTime() {
        Set<String> seen = new HashSet<>();
        assertTrue(GuideRules.firstTime(seen, "start"));
        assertFalse(GuideRules.firstTime(seen, "start"));
        assertTrue(GuideRules.firstTime(seen, "wheel_turn"));
    }

    @Test void unknownHintsNeverShow() {
        assertFalse(GuideRules.firstTime(new HashSet<>(), "nope"));
    }

    @Test void countersReachTheirTargetExactlyOnce() {
        Map<String, Integer> counts = new HashMap<>();
        int reached = 0;
        for (int i = 0; i < 25; i++) if (GuideRules.bump(counts, "not_one_step_closer", 10)) reached++;
        assertEquals(1, reached);
        assertEquals(25, counts.get("not_one_step_closer"));
    }

    private static JsonObject json(String path) throws Exception {
        var in = GuideRulesTest.class.getResourceAsStream(path);
        assertNotNull(in, path);
        try (in) { return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(); }
    }

    @Test void everyGoalHasAnAdvancementAndText() throws Exception {
        JsonObject lang = json("/assets/spiritarts/lang/en_us.json");
        for (String goal : GuideRules.GOALS) {
            JsonObject adv = json("/data/spiritarts/advancement/" + goal + ".json");
            JsonObject crit = adv.getAsJsonObject("criteria").getAsJsonObject(goal);
            assertEquals("spiritarts:goal", crit.get("trigger").getAsString(), goal);
            assertEquals(goal, crit.getAsJsonObject("conditions").get("goal").getAsString());
            assertTrue(lang.has("advancements.spiritarts." + goal + ".title"), goal);
            assertTrue(lang.has("advancements.spiritarts." + goal + ".description"), goal);
        }
    }

    @Test void everyHintHasText() throws Exception {
        JsonObject lang = json("/assets/spiritarts/lang/en_us.json");
        for (String hint : GuideRules.HINTS) {
            assertTrue(lang.has("hint.spiritarts." + hint + ".title"), hint);
            assertTrue(lang.has("hint.spiritarts." + hint), hint);
        }
    }

    @Test void everyTechniqueAndDomeHasAHook() throws Exception {
        JsonObject lang = json("/assets/spiritarts/lang/en_us.json");
        for (String t : new String[]{"spatial_manipulation", "fever_jackpot", "straw_doll", "mahoragas_wheel", "idle_transfiguration", "vessel"}) {
            assertTrue(lang.has("technique.spiritarts." + t + ".summary"), t);
        }
        for (String d : new String[]{"sensory_void", "idle_death_gamble", "self_embodiment_of_perfection"}) assertTrue(lang.has("dome.spiritarts." + d + ".summary"), d);
        assertTrue(lang.has("screen.spiritarts.basics_hook"));
    }
}
