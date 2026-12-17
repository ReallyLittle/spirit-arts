package dev.spiritarts.client.screen;

import dev.spiritarts.client.RollMascot;
import dev.spiritarts.client.RollMascot.State;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.util.List;

import static dev.spiritarts.client.screen.TechniqueScreenLayout.H;
import static dev.spiritarts.client.screen.TechniqueScreenLayout.W;

/**
 * The roll screen's mascot, living on the window instead of beside it: he sits on the frame, pokes up from behind its
 * edges (so cut-off busts are hidden by the frame), leans over the page while it spins, pops in with a bounce on every
 * pose change, bobs while idle and talks in a speech bubble. Works with any pictures, placeholders included.
 */
final class RollMascotLayer {
    enum Layer { BEHIND, FRONT }

    /** Where a pose goes, relative to the window: x of its box, y of its bottom edge, box size, and drawing layer. */
    private record Spot(int x, int bottom, int w, int h, Layer layer) {}

    private static Spot spot(State pose) {
        return switch (pose) {
            case SIT -> new Spot(-26, 14, 48, 52, Layer.FRONT);         // sitting on the top-left corner, legs over the frame
            case POINT -> new Spot(W - 30, 12, 56, 48, Layer.BEHIND);   // up from behind the top-right corner, pointing at the odds
            case PEEK -> new Spot(-12, 26, 60, 54, Layer.FRONT);        // leaning over the page, pointing down at the reel
            case STICK -> new Spot(W + 6, H, 56, 74, Layer.FRONT);      // standing beside the window, pointing at it
            case WAVE -> new Spot(-22, 16, 56, 52, Layer.BEHIND);       // jumping up from behind the top-left corner
        };
    }

    private final State[] shown = new State[2];
    private final int[] changedAt = new int[2];
    private String saying = "";
    private int sayingAt;

    /** Draws both slots' poses that belong to this layer. {@code left}, {@code top}: the window's corner. */
    void draw(DrawContext ctx, Layer layer, int left, int top, int screenW, int age, float delta, State leftPose, State rightPose) {
        drawSlot(ctx, layer, 0, leftPose, left, top, screenW, age, delta);
        drawSlot(ctx, layer, 1, rightPose, left, top, screenW, age, delta);
    }

    private void drawSlot(DrawContext ctx, Layer layer, int slot, State pose, int left, int top, int screenW, int age, float delta) {
        if (pose != shown[slot]) { shown[slot] = pose; changedAt[slot] = age; }
        Spot s = spot(pose);
        if (s.layer() != layer || !fits(s, left, top, screenW)) return;
        float t = age - changedAt[slot] + delta, now = age + delta;
        float bx = left + s.x() + s.w() / 2f, by = top + s.bottom();
        float dx = 0, dy = (float) Math.sin(now * 0.12 + slot * 2) * 0.8f, scale = 1;
        if (layer == Layer.BEHIND) dy += s.h() * 0.9f * (1 - backOut(Math.min(1, t / 7f)));   // rises from behind the frame
        else scale = 0.3f + 0.7f * backOut(Math.min(1, t / 6f));                              // pops in
        if (pose == State.PEEK) dx += (float) Math.sin(now * 2.3) * 0.8f;                     // jittery while it spins
        var m = ctx.getMatrices();
        m.push();
        m.translate(bx + dx, by + dy, 0);
        m.scale(scale, scale, 1);
        RollMascot.draw(ctx, pose, -s.w() / 2, -s.h(), s.w(), s.h());
        m.pop();
    }

    private static boolean fits(Spot s, int left, int top, int screenW) {
        return left + s.x() >= 2 && left + s.x() + s.w() <= screenW - 2 && top + s.bottom() - s.h() >= 0;
    }

    /** Ease-out with a small overshoot: the bounce. */
    private static float backOut(float x) {
        float c = 1.6f, y = x - 1;
        return 1 + (c + 1) * y * y * y + c * y * y;
    }

    /** The speech bubble, beside the speaker's head on the outside, its tail pointing at him. */
    void bubble(DrawContext ctx, TextRenderer tr, Text line, State speaker, int left, int top, int screenW, int age, float delta) {
        String key = line.getString();
        if (!key.equals(saying)) { saying = key; sayingAt = age; }
        Spot sp = spot(speaker);
        if (!fits(sp, left, top, screenW)) return;
        boolean onRight = sp.x() > W / 2;                         // right-hand poses talk to the right
        int bw = 80;
        List<OrderedText> lines = tr.wrapLines(line, bw - 10);
        int bh = lines.size() * 10 + 8;
        int headY = top + sp.bottom() - Math.round(sp.h() * 0.72f);
        int x = onRight ? left + sp.x() + sp.w() + 7 : left + sp.x() - 7 - bw;
        int y = Math.max(2, headY - bh / 2);
        if (x < 2 || x + bw > screenW - 2) return;
        int tailY = Math.max(y + 4, Math.min(y + bh - 5, headY));
        float s = backOut(Math.min(1, (age - sayingAt + delta) / 5f));
        float px = onRight ? x : x + bw;                          // grows out of the tail
        var m = ctx.getMatrices();
        m.push();
        m.translate(px, tailY, 0);
        m.scale(s, s, 1);
        m.translate(-px, -tailY, 0);
        int ink = 0xFF111111, paper = 0xFFFFFFFF;
        ctx.fill(x - 1, y - 1, x + bw + 1, y + bh + 1, ink);
        ctx.fill(x, y, x + bw, y + bh, paper);
        for (int i = 0; i < 6; i++) {                             // the tail, pointing sideways at him
            int half = (6 - i) / 2;
            int tx = onRight ? x - i - 1 : x + bw + i;
            ctx.fill(tx, tailY - half - 1, tx + 1, tailY + half + 1, ink);
            if (i < 5) ctx.fill(onRight ? tx + 1 : tx - 1, tailY - half, onRight ? tx + 2 : tx, tailY + half, paper);
        }
        for (int i = 0; i < lines.size(); i++) ctx.drawText(tr, lines.get(i), x + 5, y + 5 + i * 10, ink, false);
        m.pop();
    }
}
