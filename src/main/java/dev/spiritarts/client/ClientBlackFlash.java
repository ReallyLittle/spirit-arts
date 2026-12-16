package dev.spiritarts.client;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.combat.BlackFlash;
import dev.spiritarts.combat.BlackFlashRules;
import dev.spiritarts.combat.BlackFlashState;
import dev.spiritarts.data.BasicsDefinition;
import dev.spiritarts.network.BlackFlashPayload;
import dev.spiritarts.registry.ModEffects;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/**
 * The client side of Black Flash: the crosshair cue that shows the window is open, the zone's chain counter,
 * and the impact (a few warped black-red frames, a black-red flash at the screen edges, a camera shake).
 */
public final class ClientBlackFlash {
    private ClientBlackFlash() {}

    private static final Identifier WARP = SpiritArts.id("black_flash");
    private static final int WARP_TICKS = 4, FLASH_TICKS = 7, SHAKE_TICKS = 8;

    private static int warp, flash, shake, strength = 1;
    private static boolean warpOn;

    public static void onPayload(MinecraftClient client, BlackFlashPayload p) {
        ClientPlayerEntity player = client.player;
        if (player == null) return;
        boolean involved = player.getId() == p.attackerId() || player.getId() == p.targetId();
        strength = Math.min(p.chain(), 4);
        if (involved) {
            warp = WARP_TICKS;
            flash = FLASH_TICKS;
            shake = SHAKE_TICKS;
        } else if (player.squaredDistanceTo(p.x(), p.y(), p.z()) < 16 * 16) {
            shake = SHAKE_TICKS / 2; // a bystander feels it too, less
        }
    }

    public static void tick(MinecraftClient client) {
        if (warp > 0) warp--;
        if (flash > 0) flash--;
        if (shake > 0) shake--;
        boolean want = warp > 0;
        if (want != warpOn) {
            try {
                var post = foundry.veil.api.client.render.VeilRenderSystem.renderer().getPostProcessingManager();
                if (want) post.add(WARP); else post.remove(WARP);
                warpOn = want;
            } catch (RuntimeException ignored) {
                // Renderer not ready; try again next tick.
            }
        }
    }

    /** Camera shake in degrees, read by CameraMixin. Decays over the shake. */
    public static float shakeYaw(float tickDelta) { return shakeAt(tickDelta, 1.7f); }
    public static float shakePitch(float tickDelta) { return shakeAt(tickDelta, 2.3f); }

    private static float shakeAt(float tickDelta, float freq) {
        if (shake <= 0) return 0f;
        float left = (shake - tickDelta) / SHAKE_TICKS;
        float t = (MinecraftClient.getInstance().player == null ? 0 : MinecraftClient.getInstance().player.age) + tickDelta;
        return MathHelper.sin(t * freq * 3.1f) * left * (0.9f + 0.35f * strength);
    }

    public static void renderHud(DrawContext ctx, RenderTickCounter counter) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientPlayerEntity player = client.player;
        if (player == null || client.options.hudHidden || player.isSpectator()) return;
        float delta = counter.getTickDelta(true);
        drawFlash(ctx, delta);
        if (!ClientSpiritState.received || client.options.getPerspective() != Perspective.FIRST_PERSON) return;
        drawCue(ctx, client, player, delta);
    }

    /** Black and red closing in from the edges, fading out. */
    private static void drawFlash(DrawContext ctx, float delta) {
        if (flash <= 0) return;
        float f = MathHelper.clamp((flash - delta) / FLASH_TICKS, 0f, 1f);
        int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
        int bands = 10, depth = Math.max(w, h) / 9;
        for (int i = 0; i < bands; i++) {
            float k = 1f - i / (float) bands;
            int a = (int) (200 * f * k * k);
            int col = (a << 24) | (i < 3 ? 0x000000 : 0x7A0008);
            int d0 = i * depth / bands, d1 = (i + 1) * depth / bands;
            ctx.fill(0, d0, w, d1, col);
            ctx.fill(0, h - d1, w, h - d0, col);
            ctx.fill(d0, d1, d1, h - d1, col);
            ctx.fill(w - d1, d1, w - d0, h - d1, col);
        }
    }

    /** Sparks on the crosshair while the window is open; the chain count while In the Zone. */
    private static void drawCue(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player, float delta) {
        BasicsDefinition.BlackFlash cfg = ClientDefinitions.basics().blackFlash();
        StatusEffectInstance zone = player.getStatusEffect(ModEffects.IN_THE_ZONE);
        int chain = BlackFlashRules.chain(zone != null, zone == null ? 0 : zone.getAmplifier());
        float window = BlackFlashRules.window(chain, cfg.baseWindowTicks(), cfg.windowPerChain(), cfg.chainCap());
        float since = BlackFlash.ticksSinceFullCharge(player, ((BlackFlashState) player).spiritarts$ticksSinceSwing() + delta);
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;

        if (chain > 0) { // the zone: faint black-red corners and the count
            int a = 0x60 + (int) (0x30 * (0.5f + 0.5f * MathHelper.sin((player.age + delta) * 0.25f)));
            int red = (a << 24) | 0xC0182A;
            for (int[] s : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
                int x = cx + s[0] * 7, y = cy + s[1] * 7; // an L pointing outward
                ctx.fill(Math.min(x, x + s[0] * 3), y, Math.max(x, x + s[0] * 3) + 1, y + 1, red);
                ctx.fill(x, Math.min(y, y + s[1] * 3), x + 1, Math.max(y, y + s[1] * 3) + 1, red);
            }
            ctx.getMatrices().push();
            ctx.getMatrices().translate(cx + 9, cy + 4, 0);
            ctx.getMatrices().scale(0.75f, 0.75f, 1f);
            ctx.drawTextWithShadow(client.textRenderer, Text.literal("×" + chain), 0, 0, 0xE8304A);
            ctx.getMatrices().pop();
        }

        if (BlackFlashRules.inWindow(since, window)) { // window open: black sparks with red cores
            float left = 1f - since / Math.max(window, 1f);
            int r = 4 + Math.round(2 * left);
            for (int[] s : new int[][]{{-1, -1}, {1, -1}, {-1, 1}, {1, 1}}) {
                int x = cx + s[0] * r, y = cy + s[1] * r;
                ctx.fill(x - 1, y - 1, x + 2, y + 2, 0xE0000000);
                ctx.fill(x, y, x + 1, y + 1, 0xFFFF2A3A);
            }
        }
    }
}
