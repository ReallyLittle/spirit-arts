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
    private static int flash, perks;
    private static final net.minecraft.util.Identifier GOLD_SCREEN = dev.spiritarts.SpiritArts.id("jackpot");
    private static final String[] PERKS = {"se", "cooldowns", "power", "heal", "undying", "speed", "domain"};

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
        if (jackpot && !hadJackpot) { flash = 30; perks = 200; } // the moment it hits: a gold flash and what you won
        if (perks > 0) perks--;
        goldScreen(jackpot);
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
        perks = 0;
        hadJackpot = false;
        goldScreen(false);
        if (music != null) MinecraftClient.getInstance().getSoundManager().stop(music);
        music = null;
    }

    /** Veil post effect: the world turns gold while the jackpot lasts. */
    private static void goldScreen(boolean on) {
        try {
            var post = foundry.veil.api.client.render.VeilRenderSystem.renderer().getPostProcessingManager();
            if (on && !post.isActive(GOLD_SCREEN)) post.add(GOLD_SCREEN);
            else if (!on && post.isActive(GOLD_SCREEN)) post.remove(GOLD_SCREEN);
        } catch (RuntimeException ignored) {
            // Renderer not ready yet (title screen); try again next tick.
        }
    }

    /** A small list of what a jackpot gives you, bottom left, for the first 10 seconds. */
    private static void drawPerks(DrawContext ctx, MinecraftClient mc) {
        if (perks <= 0) return;
        var tr = mc.textRenderer;
        int alpha = (int) (255 * Math.min(1f, perks / 30f));
        if (alpha < 8) return;
        float scale = 0.75f;
        int line = 9, w = tr.getWidth(Text.translatable("hud.spiritarts.jackpot.perks"));
        for (String k : PERKS) w = Math.max(w, tr.getWidth(Text.translatable("hud.spiritarts.jackpot.perk." + k)) + 8);
        int h = 4 + (PERKS.length + 1) * line;
        ctx.getMatrices().push();
        ctx.getMatrices().translate(4, ctx.getScaledWindowHeight() - 4 - h * scale, 0);
        ctx.getMatrices().scale(scale, scale, 1f);
        ctx.fill(0, 0, w + 8, h, (alpha * 2 / 3 << 24) | 0x1A1005);
        ctx.fill(0, 0, 1, h, (alpha << 24) | 0xFFC83D);
        ctx.drawTextWithShadow(tr, Text.translatable("hud.spiritarts.jackpot.perks").formatted(Formatting.GOLD, Formatting.BOLD),
                4, 3, (alpha << 24) | 0xFFFFFF);
        for (int i = 0; i < PERKS.length; i++) {
            ctx.drawTextWithShadow(tr, Text.literal("✦ ").formatted(Formatting.YELLOW)
                    .append(Text.translatable("hud.spiritarts.jackpot.perk." + PERKS[i])),
                    4, 3 + (i + 1) * line, (alpha << 24) | 0xFFFFFF);
        }
        ctx.getMatrices().pop();
    }

    static void renderHud(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.options.hudHidden) return;
        int cx = ctx.getScaledWindowWidth() / 2;
        if (flash > 0) {
            int a = (int) (180 * flash / 30f * ClientSettings.get().screenFlashes);
            ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), (a << 24) | 0xFFD040);
        }
        drawPerks(ctx, mc);
        StatusEffectInstance jp = mc.player.getStatusEffect(ModEffects.JACKPOT);
        if (jp != null) {
            int s = jp.getDuration() / 20;
            Text t = Text.translatable("hud.spiritarts.jackpot", s / 60, String.format("%02d", s % 60))
                    .formatted(Formatting.GOLD, Formatting.BOLD);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, t, cx, ctx.getScaledWindowHeight() - 62, 0xFFFFFFFF);
        }
        if (ClientStandoff.active()) standoffHeader(ctx, mc, cx);
        if (last == null || (age >= SHOW_TICKS && !ClientStandoff.active())) return;
        reels(ctx, mc, cx, 22, tick.getTickDelta(false));
    }

    /**
     * Top middle, above the reels: whose gamble this is. Gold for the caster ("YOUR GAMBLE"), red for the enemy
     * ("STEVE'S GAMBLE"), and for the enemy a short card with the rules for the first few seconds.
     */
    private static void standoffHeader(DrawContext ctx, MinecraftClient mc, int cx) {
        boolean mine = ClientStandoff.mine();
        String name = ClientStandoff.casterName();
        int side = mine ? 0xFFFFC040 : 0xFFFF5050;
        Text title = mine ? Text.translatable("hud.spiritarts.gamble.yours")
                : Text.translatable("hud.spiritarts.gamble.theirs", name.toUpperCase(java.util.Locale.ROOT));
        ctx.drawCenteredTextWithShadow(mc.textRenderer, title.copy().formatted(Formatting.BOLD), cx, 8, side);
        int cell = 22, w = cell * 3 + 4 * 2;
        ctx.drawBorder(cx - w / 2 - 6, 16, w + 12, cell + 12, side);
        Text sub = mine ? Text.translatable("hud.spiritarts.gamble.yours_sub")
                : Text.translatable("hud.spiritarts.gamble.theirs_sub", name);
        ctx.drawCenteredTextWithShadow(mc.textRenderer, sub, cx, 52, side);
        if (!mine && ClientStandoff.ticks() < 140) {
            int y = 96;
            ctx.fill(cx - 130, y - 6, cx + 130, y + 36, 0xC0101018);
            ctx.drawBorder(cx - 130, y - 6, 260, 42, side);
            for (int i = 1; i <= 3; i++) {
                ctx.drawCenteredTextWithShadow(mc.textRenderer, Text.translatable("hud.spiritarts.gamble.rules." + i, name),
                        cx, y + (i - 1) * 11, 0xFFFFFFFF);
            }
        }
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
        int line = y + cell + 19;
        if (ClientStandoff.active()) line = y + cell + 20 + 11; // under "whose gamble"; the effects don't apply here
        else ctx.drawCenteredTextWithShadow(mc.textRenderer, effect, cx, y + cell + 8, colour);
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
