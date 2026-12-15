package dev.spiritarts.client;

import dev.spiritarts.network.DomeViewPayload;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.List;

/** The domes the server says are near the local player, and the clash bar. */
public final class ClientDomes {
    private static List<DomeViewPayload.View> views = List.of();

    private ClientDomes() {}

    static void apply(DomeViewPayload payload) { views = payload.domes(); }

    public static List<DomeViewPayload.View> views() { return views; }

    static void reset() { views = List.of(); }

    /** While your dome is clashing: your barrier (blue) against theirs (red), top of the screen. */
    static void renderHud(DrawContext ctx, RenderTickCounter tick) {
        for (DomeViewPayload.View v : views) {
            if (v.clashOwn() <= 0f && v.clashOther() <= 0f) continue;
            int half = 60, h = 5, cx = ctx.getScaledWindowWidth() / 2, y = 52;
            ctx.fill(cx - half - 2, y - 2, cx + half + 2, y + h + 2, 0xC0000000);
            int own = Math.round(half * Math.min(1f, v.clashOwn() / 100f));
            int other = Math.round(half * Math.min(1f, v.clashOther() / 100f));
            ctx.fill(cx - own, y, cx, y + h, 0xFF4FB8FF);
            ctx.fill(cx, y, cx + other, y + h, 0xFFE0303C);
            ctx.fill(cx, y - 2, cx + 1, y + h + 2, 0xFFFFFFFF);
            return;
        }
    }
}
