package dev.spiritarts.client;

import dev.spiritarts.dome.gamble.GambleMachine;
import dev.spiritarts.dome.gamble.ReelAnimation;
import dev.spiritarts.network.GambleSpinPayload;
import dev.spiritarts.registry.ModEffects;
import dev.spiritarts.registry.ModSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

/**
 * Idle Death Gamble on the client: the reels everyone in the dome sees, and the jackpot's music and countdown.
 */
public final class ClientGamble {
    private static final int SHOW_TICKS = 100;
    private static final int[] COLOURS = {0xFF55FF55, 0xFFFF5555, 0xFFFFAA00, 0xFFFFFFFF};

    private static final ReelAnimation REELS = new ReelAnimation();
    private static GambleSpinPayload last;
    private static int age = SHOW_TICKS;
    private static SoundInstance music;
    private static boolean hadJackpot;
    private static int flash;

    private ClientGamble() {}

    static void receive(GambleSpinPayload p) {
        last = p;
        age = 0;
        REELS.start(p.a(), p.b(), p.c(), p.riichi() != 0);
    }

    static void tick(MinecraftClient client) {
        if (age < SHOW_TICKS) { age++; REELS.tick(); }
        // The jackpot plays its song for as long as it lasts, wherever you go.
        boolean jackpot = client.player != null && client.player.hasStatusEffect(ModEffects.JACKPOT);
        if (jackpot && !hadJackpot) flash = 30; // the moment it hits: a gold flash
        hadJackpot = jackpot;
        if (flash > 0) flash--;
        var sounds = client.getSoundManager();
        if (jackpot && (music == null || !sounds.isPlaying(music))) {
            music = new PositionedSoundInstance(ModSounds.FEVER_MUSIC.getId(), SoundCategory.RECORDS, 1f, 1f,
                    Random.create(), true, 0, SoundInstance.AttenuationType.NONE, 0, 0, 0, true);
            sounds.play(music);
        } else if (!jackpot && music != null) {
            sounds.stop(music);
            music = null;
        }
    }

    static void reset() {
        last = null;
        age = SHOW_TICKS;
        flash = 0;
        hadJackpot = false;
        if (music != null) MinecraftClient.getInstance().getSoundManager().stop(music);
        music = null;
    }

    static void renderHud(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        if (flash > 0) {
            int a = (int) (180 * flash / 30f);
            ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), (a << 24) | 0xFFD040);
        }
        StatusEffectInstance jp = mc.player.getStatusEffect(ModEffects.JACKPOT);
        if (jp != null) {
            int s = jp.getDuration() / 20;
            Text t = Text.translatable("hud.spiritarts.jackpot", s / 60, String.format("%02d", s % 60))
                    .formatted(Formatting.GOLD, Formatting.BOLD);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, t, cx, ctx.getScaledWindowHeight() - 62, 0xFFFFFFFF);
        }
        if (last == null || age >= SHOW_TICKS) return;
        reels(ctx, mc, cx, 64, tick.getTickDelta(false));
    }

    private static void reels(DrawContext ctx, MinecraftClient mc, int cx, int y, float partial) {
        int cell = 22, gap = 4, w = cell * 3 + gap * 2;
        int x0 = cx - w / 2;
        int colour = last.colour() == GambleMachine.Colour.RAINBOW.ordinal()
                ? MathHelper.hsvToArgb((age % 40) / 40f, 0.8f, 1f, 255) : COLOURS[last.colour()];
        ctx.fill(x0 - 4, y - 4, x0 + w + 4, y + cell + 4, 0xE0100818);
        ctx.drawBorder(x0 - 4, y - 4, w + 8, cell + 8, colour);
        for (int r = 0; r < 3; r++) {
            int x = x0 + r * (cell + gap);
            ctx.fill(x, y, x + cell, y + cell, 0xFFF4EEDC);
            ctx.enableScissor(x, y, x + cell, y + cell);
            int digit = REELS.digit(r);
            int shift = Math.round(REELS.offset(r, partial) * cell);
            for (int k = -1; k <= 1; k++) {
                int d = 1 + Math.floorMod(digit - 1 + k, 7);
                int ty = y + 4 + k * cell - shift;
                ctx.getMatrices().push();
                ctx.getMatrices().translate(x + cell / 2f, ty, 0);
                ctx.getMatrices().scale(2f, 2f, 1f);
                ctx.drawCenteredTextWithShadow(mc.textRenderer, String.valueOf(d), 0, 0, d == 7 ? 0xFFE0303C : 0xFF202030);
                ctx.getMatrices().pop();
            }
            ctx.disableScissor();
        }
        Text effect = Text.translatable("hud.spiritarts.gamble.effect." + GambleMachine.Effect.values()[last.effect()]
                .name().toLowerCase());
        ctx.drawCenteredTextWithShadow(mc.textRenderer, effect, cx, y + cell + 8, colour);
        int line = y + cell + 19;
        if (last.riichi() != 0 && !REELS.spinning(1)) {
            Text riichi = Text.translatable("hud.spiritarts.gamble.riichi." + GambleMachine.Riichi.values()[last.riichi()]
                    .name().toLowerCase());
            ctx.drawCenteredTextWithShadow(mc.textRenderer, riichi, cx, line, 0xFFFFE27A);
            line += 11;
        }
        if (last.jackpot() && !REELS.anySpinning() && (age / 3) % 2 == 0) {
            ctx.getMatrices().push();
            ctx.getMatrices().translate(cx, line, 0);
            ctx.getMatrices().scale(2f, 2f, 1f);
            ctx.drawCenteredTextWithShadow(mc.textRenderer,
                    Text.translatable("hud.spiritarts.gamble.jackpot").formatted(Formatting.GOLD, Formatting.BOLD), 0, 0, 0xFFFFFFFF);
            ctx.getMatrices().pop();
        }
    }
}
