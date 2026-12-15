package dev.spiritarts.client;

import dev.spiritarts.alert.AlertAnimation;
import dev.spiritarts.alert.AlertTime;
import dev.spiritarts.network.AlertPayload;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Queue;

/** Draws alert cards one at a time: a black card at the top middle with the clock, NAME VERB, and a subtitle. */
public final class AlertOverlay {
    private AlertOverlay() {}

    private static final int NAME_RED = 0xE0303C, WHITE = 0xFFFFFF, TIME_GREY = 0xBDBDBD;
    private static final int PAD_X = 16, PAD_Y = 8, TOP = 6;

    private record Card(String time, String name, String verb, String subtitle) {}

    private static final Queue<Card> QUEUE = new ArrayDeque<>();
    private static Card current;
    private static long shownAt;

    static void receive(AlertPayload p) {
        String sub = p.subtitleKey().isEmpty() ? "" : Text.translatable(p.subtitleKey()).getString();
        QUEUE.add(new Card(AlertTime.format(p.timeOfDay()), p.name().toUpperCase(Locale.ROOT),
                Text.translatable(p.verbKey()).getString().toUpperCase(Locale.ROOT), sub.toUpperCase(Locale.ROOT)));
    }

    static void reset() {
        QUEUE.clear();
        current = null;
    }

    static void render(DrawContext ctx, RenderTickCounter tickCounter) {
        long now = Util.getMeasuringTimeMs();
        if (current == null || AlertAnimation.finished(now - shownAt)) {
            current = QUEUE.poll();
            shownAt = now;
            if (current == null) return;
        }
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.options.hudHidden) return;
        float a = AlertAnimation.alpha(now - shownAt);
        int textAlpha = Math.round(a * 255);
        if (textAlpha < 5) return; // the font draws near-zero alpha as fully opaque

        TextRenderer tr = client.textRenderer;
        Card c = current;
        String gap = "  ";
        int mainW = 2 * (tr.getWidth(c.name()) + tr.getWidth(gap) + tr.getWidth(c.verb()));
        int w = Math.max(mainW, Math.max(tr.getWidth(c.time()), tr.getWidth(c.subtitle()))) + 2 * PAD_X;
        boolean hasSub = !c.subtitle().isEmpty();
        int h = PAD_Y + 9 + 4 + 16 + (hasSub ? 5 + 9 : 0) + PAD_Y;
        int x = (ctx.getScaledWindowWidth() - w) / 2;
        int y = TOP - Math.round((1f - a) * 4); // drifts down slightly as it fades in
        int cx = x + w / 2;

        ctx.fill(x, y, x + w, y + h, Math.round(a * 0xE6) << 24);
        int ty = y + PAD_Y;
        ctx.drawText(tr, c.time(), cx - tr.getWidth(c.time()) / 2, ty, (textAlpha << 24) | TIME_GREY, false);
        ty += 9 + 4;

        ctx.getMatrices().push();
        ctx.getMatrices().translate(cx - mainW / 2f, ty, 0);
        ctx.getMatrices().scale(2f, 2f, 1f);
        ctx.drawText(tr, c.name(), 0, 0, (textAlpha << 24) | NAME_RED, false);
        ctx.drawText(tr, c.verb(), tr.getWidth(c.name()) + tr.getWidth(gap), 0, (textAlpha << 24) | WHITE, false);
        ctx.getMatrices().pop();
        ty += 16 + 5;

        if (hasSub) {
            ctx.drawText(tr, c.subtitle(), cx - tr.getWidth(c.subtitle()) / 2, ty, (textAlpha << 24) | WHITE, false);
        }
    }
}
