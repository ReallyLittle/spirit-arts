package dev.spiritarts.client;

import dev.spiritarts.SpiritArts;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/**
 * The mascot poses on either side of the roll screen. Left of the window: SIT while browsing, PEEK while spinning,
 * WAVE when it lands. Right of the window: POINT while browsing, STICK while spinning and after.
 * Each is {@code assets/spiritarts/textures/gui/roll/roll_<pose>.png} (a resource pack, e.g. a server resource pack,
 * can replace them for everyone), or for one player a PNG of the same name in {@code .minecraft/config/spiritarts/images/}.
 */
public final class RollMascot {
    private RollMascot() {}

    public enum State { SIT, POINT, PEEK, STICK, WAVE }

    private record Tex(Identifier id, int w, int h) {}
    private static final Map<State, Tex> CACHE = new EnumMap<>(State.class);
    private static final int BUILTIN_W = 64, BUILTIN_H = 80;

    public static Path folder() { return FabricLoader.getInstance().getConfigDir().resolve("spiritarts").resolve("images"); }

    /** Creates the images folder with a how-to note, once. */
    public static void writeHelp() {
        try {
            Path dir = folder(), readme = dir.resolve("README.txt");
            if (Files.exists(readme) && Files.readString(readme).contains("roll_sit.png")) return; // older notes are rewritten
            Files.createDirectories(dir);
            Files.writeString(readme, """
                    Spirit Arts: pictures beside the Roll button
                    ============================================
                    Put your own PNG images in this folder to replace the labeled placeholders:

                      Left of the window
                        roll_sit.png    while you browse the characters (sitting, thinking)
                        roll_peek.png   while the roll spins (leaning in, pointing at the reel)
                        roll_wave.png   when the roll lands (waving)
                      Right of the window
                        roll_point.png  while you browse (pointing left, at the window)
                        roll_stick.png  while it spins and after (pointer stick, pointing left)

                    Transparent PNGs of any size work; they're fitted into a 4-wide by 5-tall box,
                    standing on its bottom edge. Restart Minecraft to see a change.
                    Delete a file to get the placeholder back.

                    This folder only changes your own game. To give every player on a server the
                    same pictures automatically, put them in a resource pack instead, at
                      assets/spiritarts/textures/gui/roll/roll_<pose>.png
                    and set it as the server's resource pack (resource-pack in server.properties).
                    """);
        } catch (Exception e) {
            SpiritArts.LOGGER.warn("Could not write {}: {}", folder(), e.getMessage());
        }
    }

    private static Tex tex(State s) {
        return CACHE.computeIfAbsent(s, st -> {
            String name = "roll_" + st.name().toLowerCase();
            Path file = folder().resolve(name + ".png");
            if (Files.isRegularFile(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    NativeImage img = NativeImage.read(in);
                    Identifier id = SpiritArts.id("dynamic/" + name);
                    MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(img));
                    return new Tex(id, img.getWidth(), img.getHeight());
                } catch (Exception e) {
                    SpiritArts.LOGGER.warn("Could not load {}, using the placeholder: {}", file, e.getMessage());
                }
            }
            return new Tex(SpiritArts.id("textures/gui/roll/" + name + ".png"), BUILTIN_W, BUILTIN_H);
        });
    }

    /** Draws the picture fitted (aspect kept) into the box, standing on its bottom edge. */
    public static void draw(DrawContext ctx, State s, int x, int y, int boxW, int boxH) {
        Tex t = tex(s);
        float scale = Math.min(boxW / (float) t.w(), boxH / (float) t.h());
        int w = Math.max(1, Math.round(t.w() * scale)), h = Math.max(1, Math.round(t.h() * scale));
        ctx.drawTexture(t.id(), x + (boxW - w) / 2, y + boxH - h, w, h, 0, 0, t.w(), t.h(), t.w(), t.h());
    }
}
