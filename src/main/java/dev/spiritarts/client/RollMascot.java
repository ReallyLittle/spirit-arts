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
 * The picture beside the Roll button: idle, spinning, win. Anyone can swap them without rebuilding the mod by putting
 * {@code roll_idle.png}, {@code roll_spin.png} and {@code roll_win.png} in {@code .minecraft/config/spiritarts/images/}.
 * Otherwise the built-in placeholders are shown.
 */
public final class RollMascot {
    private RollMascot() {}

    public enum State { IDLE, SPIN, WIN }

    private record Tex(Identifier id, int w, int h) {}
    private static final Map<State, Tex> CACHE = new EnumMap<>(State.class);
    private static final int BUILTIN_W = 64, BUILTIN_H = 80;

    public static Path folder() { return FabricLoader.getInstance().getConfigDir().resolve("spiritarts").resolve("images"); }

    /** Creates the images folder with a how-to note, once. */
    public static void writeHelp() {
        try {
            Path dir = folder(), readme = dir.resolve("README.txt");
            if (Files.exists(readme)) return;
            Files.createDirectories(dir);
            Files.writeString(readme, """
                    Spirit Arts: pictures beside the Roll button
                    ============================================
                    Put your own PNG images in this folder to replace the placeholders:

                      roll_idle.png  shown while you browse the characters
                      roll_spin.png  shown while the roll is spinning
                      roll_win.png   shown when the roll lands

                    Any size works; tall pictures (about 4 wide by 5 tall) fit best.
                    Restart Minecraft to see a change. Delete a file to get the placeholder back.
                    This folder only changes your own game. To give everyone on the server the same pictures,
                    they each copy these files into their own config/spiritarts/images folder.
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
