package dev.spiritarts.client.render;

import dev.spiritarts.SpiritArts;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;

/**
 * Grey, corpse-like copies of vanilla textures, made in memory from the player's own resources when first needed (no
 * Mojang art is shipped). Slightly darkened with a little extra contrast so it reads as dead rather than just pale.
 */
public final class GrayTextures {
    private GrayTextures() {}

    private static final Set<Identifier> MADE = new HashSet<>();

    public static Identifier of(Identifier src) {
        Identifier dst = SpiritArts.id("gray/" + src.getPath());
        if (MADE.contains(dst)) return dst;
        MinecraftClient mc = MinecraftClient.getInstance();
        try (var in = mc.getResourceManager().getResourceOrThrow(src).getInputStream()) {
            NativeImage img = NativeImage.read(in);
            for (int y = 0; y < img.getHeight(); y++) {
                for (int x = 0; x < img.getWidth(); x++) {
                    int c = img.getColor(x, y); // ABGR
                    int a = c >>> 24, b = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, r = c & 0xFF;
                    double lum = 0.3 * r + 0.59 * g + 0.11 * b;
                    int v = (int) Math.max(0, Math.min(255, (lum - 128) * 1.3 + 112));
                    img.setColor(x, y, (a << 24) | (v << 16) | (v << 8) | v);
                }
            }
            mc.getTextureManager().registerTexture(dst, new NativeImageBackedTexture(img));
            MADE.add(dst);
            return dst;
        } catch (Exception e) {
            SpiritArts.LOGGER.warn("Couldn't make grey texture from {}", src, e);
            return src;
        }
    }
}
