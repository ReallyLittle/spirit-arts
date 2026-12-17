package dev.spiritarts.client;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.spatial.SixEyesOverload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/**
 * Six Eyes overload, for a Spatial Manipulation user without a Blindfold: flowing blue static over the screen, every
 * living thing nearby glowing through walls and flickering, and every few seconds a blurry pulse with a ringing.
 */
public final class ClientSixEyes {
    private ClientSixEyes() {}

    private static final Identifier STATIC = SpiritArts.id("six_eyes_static");
    private static final int SIZE = 128, PULSE_TICKS = 30;
    private static final Random RANDOM = Random.create();
    private static boolean made;
    private static int pulse, nextPulse = 100;

    public static boolean active() {
        MinecraftClient mc = MinecraftClient.getInstance();
        return mc.player != null && SixEyesOverload.overwhelmed(mc.player, ClientSpiritState.techniqueId);
    }

    /** Read by the outline mixin: nearby living things glow through walls, flickering. */
    public static boolean outlines(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(e instanceof LivingEntity) || e == mc.player || !active()) return false;
        if (e.squaredDistanceTo(mc.player) > 40 * 40) return false;
        return ((e.getId() * 7 + e.age / 3) % 5) != 0;
    }

    public static void tick(MinecraftClient mc) {
        if (!active()) { pulse = 0; return; }
        if (pulse > 0) pulse--;
        if (--nextPulse <= 0) {
            pulse = PULSE_TICKS;
            nextPulse = 120 + RANDOM.nextInt(120);
            mc.player.playSound(SoundEvents.BLOCK_BEACON_AMBIENT, 0.9f, 1.9f);
            mc.player.playSound(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 0.6f);
        }
    }

    public static void renderHud(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!active() || mc.options.hudHidden) return;
        float delta = counter.getTickDelta(false);
        if (pulse > 0) {
            mc.gameRenderer.renderBlur(delta);
            mc.getFramebuffer().beginWrite(false);
        }
        make(mc);
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        float t = mc.player.age + delta;
        float strength = 0.35f + 0.1f * MathHelper.sin(t * 0.2f) + (pulse > 0 ? 0.35f * pulse / PULSE_TICKS : 0f);
        int ox = (int) (t * 3.1f) % SIZE, oy = (int) (t * 1.7f) % SIZE;
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        ctx.setShaderColor(0.45f, 0.75f, 1f, MathHelper.clamp(strength, 0f, 0.85f));
        ctx.drawTexture(STATIC, 0, 0, ox, oy, w, h, SIZE, SIZE);
        ctx.setShaderColor(1f, 1f, 1f, 1f);
    }

    /** A tileable speckle texture, made once in memory. */
    private static void make(MinecraftClient mc) {
        if (made) return;
        NativeImage img = new NativeImage(SIZE, SIZE, true);
        Random r = Random.create(42);
        for (int y = 0; y < SIZE; y++) for (int x = 0; x < SIZE; x++) {
            float v = r.nextFloat();
            int a = v > 0.93f ? 220 : v > 0.75f ? 90 : 0;
            img.setColor(x, y, (a << 24) | 0xFFFFFF);
        }
        mc.getTextureManager().registerTexture(STATIC, new NativeImageBackedTexture(img));
        made = true;
    }
}
