package dev.spiritarts;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Common (server-safe) code must never touch client-only classes, or dedicated servers crash. */
class ClientIsolationTest {
    private static final Path ROOT = Path.of("src/main/java/dev/spiritarts");

    @Test
    void commonCodeNeverImportsClient() throws IOException {
        List<String> offenders;
        try (Stream<Path> files = Files.walk(ROOT)) {
            offenders = files
                    .filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.toString().replace('\\', '/').contains("/client/"))
                    .filter(p -> {
                        try {
                            String src = Files.readString(p);
                            return src.contains("import net.minecraft.client")
                                    || src.contains("import dev.spiritarts.client");
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    })
                    .map(Path::toString)
                    .toList();
        }
        assertTrue(offenders.isEmpty(), "Common files importing client code: " + offenders);
    }
}
