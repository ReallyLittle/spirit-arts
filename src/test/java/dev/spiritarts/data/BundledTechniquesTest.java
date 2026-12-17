package dev.spiritarts.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** Every technique the mod ships must pass the loader's rules, or it silently vanishes from the picker. */
class BundledTechniquesTest {
    private static JsonObject read(String path) throws Exception {
        var in = BundledTechniquesTest.class.getResourceAsStream("/data/spiritarts/spiritarts/" + path + ".json");
        assertNotNull(in, path);
        try (in) { return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject(); }
    }

    @Test void everyShippedTechniqueDecodesAndItsAbilitiesAndDomeExist() throws Exception {
        for (String t : new String[]{"spatial_manipulation", "fever_jackpot", "straw_doll", "mahoragas_wheel", "idle_transfiguration", "vessel"}) {
            JsonObject json = read("technique/" + t);
            assertTrue(TechniqueDefinition.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, json).result().isPresent(), t);
            for (var a : json.getAsJsonArray("abilities")) read("ability/" + a.getAsString().substring("spiritarts:".length()));
            String ultimate = json.get("ultimate").getAsString().substring("spiritarts:".length());
            boolean dome = BundledTechniquesTest.class.getResource("/data/spiritarts/spiritarts/dome/" + ultimate + ".json") != null;
            read((dome ? "dome/" : "ability/") + ultimate);
        }
    }
}
