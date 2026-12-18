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
 * The client side of Black Flash: the red tip on the attack-indicator sword while primed, the zone's chain counter,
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
        boolean want = warp > 0 && ClientSettings.get().screenWarp;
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
        return MathHelper.sin(t * freq * 3.1f) * left * (0.9f + 0.35f * strength) * (float) ClientSettings.get().cameraShake;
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
            int a = (int) (200 * f * k * k * ClientSettings.get().screenFlashes);
            int col = (a << 24) | (i < 3 ? 0x000000 : 0x7A0008);
            int d0 = i * depth / bands, d1 = (i + 1) * depth / bands;
            ctx.fill(0, d0, w, d1, col);
            ctx.fill(0, h - d1, w, h - d0, col);
            ctx.fill(d0, d1, d1, h - d1, col);
            ctx.fill(w - d1, d1, w - d0, h - d1, col);
        }
    }

    private static final Identifier CROSS_BG = Identifier.ofVanilla("hud/crosshair_attack_indicator_background");
    private static final Identifier CROSS_FILL = Identifier.ofVanilla("hud/crosshair_attack_indicator_progress");
    private static final Identifier HOTBAR_BG = Identifier.ofVanilla("hud/hotbar_attack_indicator_background");
    private static final Identifier HOTBAR_FILL = Identifier.ofVanilla("hud/hotbar_attack_indicator_progress");

    /**
     * While the fist is primed, the tip of vanilla's attack-indicator sword turns dark red: "click here". It fills red
     * as the swing charges into it, and glows for the whole window (the full sword stays drawn until it closes,
     * since vanilla hides a full bar). The chain count sits above the crosshair while In the Zone.
     */
    private static void drawCue(DrawContext ctx, MinecraftClient client, ClientPlayerEntity player, float delta) {
        int cx = ctx.getScaledWindowWidth() / 2, cy = ctx.getScaledWindowHeight() / 2;
        StatusEffectInstance zone = player.getStatusEffect(ModEffects.IN_THE_ZONE);
        int chain = BlackFlashRules.chain(zone != null, zone == null ? 0 : zone.getAmplifier());
        if (chain > 0) {
            ctx.getMatrices().push();
            ctx.getMatrices().translate(cx + 7, cy - 13, 0);
            ctx.getMatrices().scale(0.75f, 0.75f, 1f);
            ctx.drawTextWithShadow(client.textRenderer, Text.literal("×" + chain), 0, 0, 0xE8304A);
            ctx.getMatrices().pop();
        }
        if (!player.hasStatusEffect(ModEffects.PRIMED)) return;

        BasicsDefinition.BlackFlash cfg = ClientDefinitions.basics().blackFlash();
        float window = BlackFlashRules.window(chain, cfg.baseWindowTicks(), cfg.windowPerChain(), cfg.chainCap());
        float since = BlackFlash.ticksSinceFullCharge(player, ((BlackFlashState) player).spiritarts$ticksSinceSwing() + delta);
        boolean open = BlackFlashRules.inWindow(since, window);
        if (since > window) return; // too late: vanilla's bar is gone, and so is the moment
        float glow = open ? 0.75f + 0.25f * MathHelper.sin((player.age + delta) * 1.3f) : 0f;
        float progress = player.getAttackCooldownProgress(0f);

        switch (client.options.getAttackIndicator().getValue()) {
            case CROSSHAIR -> { // a little sword, hilt left, tip right: the tip is the last 4 pixels
                int x = cx - 8, y = cy - 7 + 16;
                if (open) {
                    ctx.drawGuiTexture(CROSS_BG, x, y, 16, 4);
                    ctx.drawGuiTexture(CROSS_FILL, x, y, 16, 4);
                }
                int filled = open ? 16 : (int) (progress * 17f);
                tint(ctx, CROSS_BG, x, y, 16, 4, x + 12, y, x + 16, y + 4, 0.42f, 0.03f, 0.06f);
                if (filled > 12) {
                    float[] c = tipColour(open, glow);
                    tint(ctx, CROSS_FILL, x, y, 16, 4, x + 12, y, x + Math.min(filled, 16), y + 4, c[0], c[1], c[2]);
                }
            }
            case HOTBAR -> { // a diagonal sword filling from the bottom: the tip is the top-right corner
                boolean right = client.options.getMainArm().getValue() == net.minecraft.util.Arm.RIGHT;
                int x = right ? cx + 91 + 6 : cx - 91 - 22, y = ctx.getScaledWindowHeight() - 20;
                if (open) {
                    ctx.drawGuiTexture(HOTBAR_BG, x, y, 18, 18);
                    ctx.drawGuiTexture(HOTBAR_FILL, x, y, 18, 18);
                }
                int filled = open ? 18 : (int) (progress * 19f);
                tint(ctx, HOTBAR_BG, x, y, 18, 18, x + 11, y, x + 18, y + 7, 0.42f, 0.03f, 0.06f);
                int top = y + 18 - filled;
                if (top < y + 7) {
                    float[] c = tipColour(open, glow);
                    tint(ctx, HOTBAR_FILL, x, y, 18, 18, x + 11, Math.max(top, y), x + 18, y + 7, c[0], c[1], c[2]);
                }
            }
            default -> {}
        }
    }

    /** Charging into the tip: deep red. The window: a bright, pulsing red. */
    private static float[] tipColour(boolean open, float glow) {
        return open ? new float[]{1f, 0.12f + 0.25f * glow, 0.18f + 0.2f * glow} : new float[]{0.85f, 0.08f, 0.12f};
    }

    /** Redraws a vanilla sprite tinted, clipped to one part of it. */
    private static void tint(DrawContext ctx, Identifier sprite, int x, int y, int w, int h,
                             int x0, int y0, int x1, int y1, float r, float g, float b) {
        if (x1 <= x0 || y1 <= y0) return;
        ctx.enableScissor(x0, y0, x1, y1);
        ctx.setShaderColor(r, g, b, 1f);
        ctx.drawGuiTexture(sprite, x, y, w, h);
        ctx.setShaderColor(1f, 1f, 1f, 1f);
        ctx.disableScissor();
    }
}
