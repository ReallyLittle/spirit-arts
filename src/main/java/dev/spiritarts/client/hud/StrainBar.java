package dev.spiritarts.client.hud;

import dev.spiritarts.ability.spatial.StrainRules;
import dev.spiritarts.client.ClientSpiritState;
import net.minecraft.client.gui.DrawContext;

/** Spatial Manipulation's Strain: a thin purple bar above the SE pips. Flashes deep red while Strained. No text. */
public final class StrainBar {
    private StrainBar() {}

    public static void draw(DrawContext ctx, int x, int y, int w, int age) {
        boolean strained = ClientSpiritState.strainedTicks > 0;
        float s = ClientSpiritState.strain;
        if (s <= 0f && !strained) return;
        int fill = strained ? w : Math.round(w * Math.min(1f, s / StrainRules.MAX));
        ctx.fill(x - 1, y - 1, x + w + 1, y + 2, 0xA0000000);
        int color;
        if (strained) color = (age / 4) % 2 == 0 ? 0xFFB01030 : 0xFF600818;
        else if (s >= 75f) color = (age / 6) % 2 == 0 ? 0xFFD070FF : 0xFFA040E0; // close to cracking
        else color = 0xFF9040D8;
        // Fills from the right, like the SE pips.
        ctx.fill(x + w - fill, y, x + w, y + 1, color);
    }
}
