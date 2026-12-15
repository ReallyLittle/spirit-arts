package dev.spiritarts.client.screen;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** One page of the technique screen. Later projects add Mastery and Vows tabs by implementing this. */
public interface ScreenTab {
    Text title();

    /** GUI sprite shown on the tab. */
    Identifier icon();

    void render(DrawContext context, int x, int y, int w, int h, int mouseX, int mouseY, float delta);
}
