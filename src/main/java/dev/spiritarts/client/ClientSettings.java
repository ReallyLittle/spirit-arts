package dev.spiritarts.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.spiritarts.SpiritArts;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Each player's own display settings, saved in {@code config/spiritarts-client.json}. Comfort and accessibility only:
 * nothing here changes how abilities work.
 */
public final class ClientSettings {
    /** 0 to 1: how strong the camera shake is (Black Flash). */
    public double cameraShake = 1;
    /** 0 to 1: how strong full-screen flashes are (Black Flash edges, the jackpot). */
    public double screenFlashes = 1;
    /** Screen-warping effects (the Black Flash distortion). */
    public boolean screenWarp = true;
    /** The small tips that explain things the first time they happen. */
    public boolean hintToasts = true;
    /** The mascot around the character roll screen. */
    public boolean rollMascot = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ClientSettings current = new ClientSettings();

    public static ClientSettings get() { return current; }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("spiritarts-client.json"); }

    public static void load() {
        Path f = file();
        if (Files.exists(f)) {
            try {
                ClientSettings s = GSON.fromJson(Files.readString(f), ClientSettings.class);
                if (s != null) current = s.clamped();
            } catch (IOException | RuntimeException e) {
                SpiritArts.LOGGER.warn("Couldn't read {}, using defaults: {}", f, e.getMessage());
            }
        }
        save();
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(current));
        } catch (IOException e) {
            SpiritArts.LOGGER.warn("Couldn't save {}: {}", file(), e.getMessage());
        }
    }

    private ClientSettings clamped() {
        cameraShake = Math.max(0, Math.min(1, cameraShake));
        screenFlashes = Math.max(0, Math.min(1, screenFlashes));
        return this;
    }
}
