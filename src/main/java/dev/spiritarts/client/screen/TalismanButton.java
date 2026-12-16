package dev.spiritarts.client.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.spiritarts.SpiritArts;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ButtonTextures;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

/** A vanilla button drawn in the talisman style: lacquer and gold, red seal when hovered. */
public class TalismanButton extends ButtonWidget {
    private static final ButtonTextures TEXTURES = new ButtonTextures(
            SpiritArts.id("screen/button"), SpiritArts.id("screen/button_disabled"), SpiritArts.id("screen/button_highlighted"));

    public TalismanButton(int x, int y, int w, int h, Text message, PressAction onPress) {
        super(x, y, w, h, message, onPress, DEFAULT_NARRATION_SUPPLIER);
    }

    @Override
    protected void renderWidget(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.setShaderColor(1f, 1f, 1f, alpha);
        RenderSystem.enableBlend();
        RenderSystem.enableDepthTest();
        ctx.drawGuiTexture(TEXTURES.get(active, isSelected()), getX(), getY(), getWidth(), getHeight());
        ctx.setShaderColor(1f, 1f, 1f, 1f);
        int color = active ? 0xF4E6C0 : 0x8A7C6A;
        drawMessage(ctx, MinecraftClient.getInstance().textRenderer, color | MathHelper.ceil(alpha * 255f) << 24);
    }
}
