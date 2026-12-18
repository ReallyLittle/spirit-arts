package dev.spiritarts.client;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.toast.Toast;
import net.minecraft.client.toast.ToastManager;

/**
 * A tip pop-up with the mascot leaning on its left edge, pointing at it with his stick. Wraps the vanilla pop-up so it
 * keeps vanilla's look and timing; the picture is the roll screen's "stick" pose (replaceable by a resource pack).
 */
final class HakariToast implements Toast {
    private static final int MASCOT_W = 34, BOX_W = 40, BOX_H = 50;
    private final Toast inner;

    HakariToast(Toast inner) { this.inner = inner; }

    @Override
    public Visibility draw(DrawContext ctx, ToastManager manager, long startTime) {
        var m = ctx.getMatrices();
        m.push();
        m.translate(MASCOT_W, 0, 0);
        Visibility v = inner.draw(ctx, manager, startTime);
        m.pop();
        // The stick pose points left; mirror it so he points at the tip, standing on the pop-up's bottom edge.
        m.push();
        m.translate(BOX_W, 0, 50);
        m.scale(-1, 1, 1);
        RollMascot.draw(ctx, RollMascot.State.STICK, 0, inner.getHeight() + 4 - BOX_H, BOX_W, BOX_H);
        m.pop();
        return v;
    }

    @Override public Object getType() { return inner.getType(); }
    @Override public int getWidth() { return inner.getWidth() + MASCOT_W; }
    @Override public int getHeight() { return inner.getHeight(); }
    @Override public int getRequiredSpaceCount() { return inner.getRequiredSpaceCount(); }
}
