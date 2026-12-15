package dev.spiritarts.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.SpiritArts;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Server-owner settings in {@code config/spiritarts.json}. Balance numbers live in datapacks, not here.
 */
public record SpiritServerConfig(int awakeningXp, boolean abilitiesBreakBlocks, int burnoutTicks) {
    /** Burnout after a dome: 2 min 30 s. */
    public static final SpiritServerConfig DEFAULT = new SpiritServerConfig(100, true, 3000);

    public static final Codec<SpiritServerConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("awakening_xp", DEFAULT.awakeningXp)
                    .forGetter(SpiritServerConfig::awakeningXp),
            Codec.BOOL.optionalFieldOf("abilities_break_blocks", DEFAULT.abilitiesBreakBlocks)
                    .forGetter(SpiritServerConfig::abilitiesBreakBlocks),
            Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("burnout_ticks", DEFAULT.burnoutTicks)
                    .forGetter(SpiritServerConfig::burnoutTicks)
    ).apply(i, SpiritServerConfig::new));

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static volatile SpiritServerConfig current = DEFAULT;

    public static SpiritServerConfig current() { return current; }

    /** Loads (and remembers) the config. A missing file is created with defaults; a broken one is left untouched. */
    public static SpiritServerConfig load(Path file) {
        current = read(file);
        return current;
    }

    private static SpiritServerConfig read(Path file) {
        try {
            if (Files.notExists(file)) {
                // Written by hand: optionalFieldOf leaves out values equal to their default.
                JsonObject json = new JsonObject();
                json.addProperty("awakening_xp", DEFAULT.awakeningXp);
                json.addProperty("abilities_break_blocks", DEFAULT.abilitiesBreakBlocks);
                json.addProperty("burnout_ticks", DEFAULT.burnoutTicks);
                Files.createDirectories(file.getParent());
                Files.writeString(file, GSON.toJson(json));
                return DEFAULT;
            }
            JsonElement json = JsonParser.parseString(Files.readString(file));
            DataResult<SpiritServerConfig> result = CODEC.parse(JsonOps.INSTANCE, json);
            if (result.error().isPresent()) {
                SpiritArts.LOGGER.error("Invalid {}, using defaults: {}", file, result.error().get().message());
                return DEFAULT;
            }
            return result.getOrThrow();
        } catch (Exception e) {
            SpiritArts.LOGGER.error("Could not read {}, using defaults: {}", file, e.getMessage());
            return DEFAULT;
        }
    }
}
