package dev.spiritarts.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SpiritServerConfigTest {
    @TempDir
    Path dir;

    @Test
    void missingFileWritesDefaults() throws Exception {
        Path file = dir.resolve("spiritarts.json");
        assertEquals(SpiritServerConfig.DEFAULT, SpiritServerConfig.load(file));
        assertTrue(Files.exists(file));
        assertTrue(Files.readString(file).contains("\"awakening_xp\": 100"));
    }

    @Test
    void partialFileFillsDefaults() throws Exception {
        Path file = dir.resolve("spiritarts.json");
        Files.writeString(file, "{\"awakening_xp\":5}");
        assertEquals(new SpiritServerConfig(5, true, 3000), SpiritServerConfig.load(file));
    }

    @Test
    void malformedFileKeepsFile() throws Exception {
        Path file = dir.resolve("spiritarts.json");
        Files.writeString(file, "{oops");
        assertEquals(SpiritServerConfig.DEFAULT, SpiritServerConfig.load(file));
        assertEquals("{oops", Files.readString(file));
    }

    @Test
    void burnoutDefault() throws Exception {
        Path file = dir.resolve("burnout.json");
        assertEquals(3000, SpiritServerConfig.load(file).burnoutTicks());
        assertTrue(Files.readString(file).contains("\"burnout_ticks\": 3000"));
    }
}
