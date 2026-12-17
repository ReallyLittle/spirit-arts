package dev.spiritarts.config;

import com.google.gson.*;
import dev.spiritarts.SpiritArts;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The character roll's settings in {@code config/spiritarts-roll.json}: easy to edit by hand, with a help note inside.
 * Read when the server starts.
 */
public record RollConfig(boolean onePlayerPerCharacter, Map<String, Integer> odds, Map<String, String> tiers) {
    public static final RollConfig DEFAULT = new RollConfig(true,
            ordered("common", 40, "uncommon", 20, "rare", 7),
            ordered("spiritarts:straw_doll", "common",
                    "spiritarts:fever_jackpot", "uncommon", "spiritarts:mahoragas_wheel", "uncommon",
                    "spiritarts:spatial_manipulation", "rare", "spiritarts:idle_transfiguration", "rare", "spiritarts:vessel", "rare"));

    private static final String[] HELP = {
            "Spirit Arts character roll. Restart the server after editing.",
            "one_player_per_character: true = nobody can roll a character another player already has.",
            "odds: how likely each tier is. These are weights, not percents: 40 is twice as likely as 20. 0 = never.",
            "tiers: which tier each character is in (common, uncommon or rare). Characters not listed count as uncommon.",
            "An op can free a player's character with /spirit technique clear <player>; they then roll again."};

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile RollConfig current = DEFAULT;

    public static RollConfig current() { return current; }

    public static void load(Path file) {
        try {
            if (Files.notExists(file)) {
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(toJson(DEFAULT)));
                current = DEFAULT;
                return;
            }
            JsonObject o = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            boolean one = o.has("one_player_per_character") ? o.get("one_player_per_character").getAsBoolean() : DEFAULT.onePlayerPerCharacter;
            Map<String, Integer> odds = new LinkedHashMap<>(DEFAULT.odds);
            if (o.has("odds")) for (var e : o.getAsJsonObject("odds").entrySet()) odds.put(e.getKey(), Math.max(0, e.getValue().getAsInt()));
            Map<String, String> tiers = new LinkedHashMap<>(DEFAULT.tiers);
            if (o.has("tiers")) for (var e : o.getAsJsonObject("tiers").entrySet()) tiers.put(e.getKey(), e.getValue().getAsString());
            current = new RollConfig(one, odds, tiers);
        } catch (Exception e) {
            SpiritArts.LOGGER.error("Could not read {}, using default roll settings: {}", file, e.getMessage());
            current = DEFAULT;
        }
    }

    private static JsonObject toJson(RollConfig c) {
        JsonObject o = new JsonObject();
        JsonArray help = new JsonArray();
        for (String h : HELP) help.add(h);
        o.add("_help", help);
        o.addProperty("one_player_per_character", c.onePlayerPerCharacter);
        JsonObject odds = new JsonObject();
        c.odds.forEach(odds::addProperty);
        o.add("odds", odds);
        JsonObject tiers = new JsonObject();
        c.tiers.forEach(tiers::addProperty);
        o.add("tiers", tiers);
        return o;
    }

    @SuppressWarnings("unchecked")
    private static <V> Map<String, V> ordered(Object... kv) {
        Map<String, V> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) m.put((String) kv[i], (V) kv[i + 1]);
        return m;
    }
}
