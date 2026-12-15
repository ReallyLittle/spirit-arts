package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.doll.DollRules;
import dev.spiritarts.ability.doll.DollSections;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import dev.spiritarts.network.DollPickPayload;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.Optional;

/**
 * Resonance: the world dims, the doll comes forward, and you drive the nail in wherever you like. Where it lands
 * decides what the enemy feels (the nearest part of the doll); nothing on screen spells it out.
 */
public class DollScreen extends Screen {
    private static final Identifier DOLL = SpiritArts.id("textures/gui/straw_doll.png");
    private static final Identifier NAIL = SpiritArts.id("textures/item/nail.png");
    private static final int POP_TICKS = 5, LINGER_TICKS = 14, SHAKE_TICKS = 6;
    /** The nail sprite's tip, in its own 16×16 pixels. */
    private static final int TIP_X = 11, TIP_Y = 12;

    private final String targets;
    private final boolean mass;
    private int age, pinAge;
    private boolean sent;
    private double pinX = -1, pinY = -1; // where the nail went in, sprite pixels

    public DollScreen(String targets, boolean mass) {
        super(Text.translatable("screen.spiritarts.doll"));
        this.targets = targets;
        this.mass = mass;
    }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    protected void init() {
        GLFW.glfwSetInputMode(client.getWindow().getHandle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
    }

    @Override
    public void removed() {
        GLFW.glfwSetInputMode(client.getWindow().getHandle(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
    }

    private int scale() { return Math.max(1, Math.min(3, (height - 60) / DollSections.HEIGHT)); }
    private int left() { return (width - DollSections.WIDTH * scale()) / 2; }
    private int top() { return (height - DollSections.HEIGHT * scale()) / 2 + 6; }

    @Override
    public void tick() {
        age++;
        if (sent) { if (++pinAge >= LINGER_TICKS) super.close(); }
        else if (age >= DollRules.PICK_TICKS) close();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float fade = Math.min(1f, (age + delta) / POP_TICKS);
        ctx.fill(0, 0, width, height, ((int) (0xD0 * fade) << 24) | 0x080404);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int s = scale(), x = left(), y = top(), w = DollSections.WIDTH * s, h = DollSections.HEIGHT * s;
        // The doll pops forward, and jolts when the nail goes in.
        float pop = MathHelper.clamp((age + delta) / POP_TICKS, 0f, 1f);
        float grow = 0.6f + 0.4f * (1f - (1f - pop) * (1f - pop));
        float shake = sent && pinAge < SHAKE_TICKS ? (SHAKE_TICKS - pinAge - delta) / SHAKE_TICKS * 3f : 0f;
        float sx = shake > 0 ? (float) (Math.random() - 0.5) * 2 * shake : 0, sy = shake > 0 ? (float) (Math.random() - 0.5) * 2 * shake : 0;
        var m = ctx.getMatrices();
        m.push();
        m.translate(x + w / 2f + sx, y + h / 2f + sy, 0);
        m.scale(grow, grow, 1f);
        m.translate(-w / 2f, -h / 2f, 0);
        ctx.drawTexture(DOLL, 0, 0, 0, 0, w, h, w, h);
        if (sent) { // the nail stays where it went in, driven a little deeper
            float depth = Math.min(1f, (pinAge + delta) / 3f);
            int nx = (int) (pinX * s) - TIP_X * 2 + Math.round(4 * depth), ny = (int) (pinY * s) - TIP_Y * 2 + Math.round(4 * depth);
            ctx.drawTexture(NAIL, nx, ny, 0, 0, 32, 32, 32, 32);
        }
        m.pop();

        Text title = Text.translatable(mass ? "screen.spiritarts.doll.mass" : "screen.spiritarts.doll.title", targets)
                .formatted(Formatting.RED, Formatting.BOLD);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, y - 22, 0xFFFFFFFF);
        if (!sent) {
            float left = 1f - Math.min(1f, (age + delta) / DollRules.PICK_TICKS);
            int bw = 80, bx = width / 2 - bw / 2, by = y - 10;
            ctx.fill(bx, by, bx + bw, by + 3, 0xFF2A1A10);
            ctx.fill(bx, by, bx + Math.round(bw * left), by + 3, left < 0.3f && age % 4 < 2 ? 0xFFFF7060 : 0xFFD94A3A);
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.doll.hint").formatted(Formatting.GRAY),
                    width / 2, y + h + 6, 0xFFAAAAAA);
            // The cursor is the nail: its tip is where it goes in.
            ctx.drawTexture(NAIL, mouseX - TIP_X * 2, mouseY - TIP_Y * 2, 0, 0, 32, 32, 32, 32);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (sent) return true;
        double px = (mouseX - left()) / scale(), py = (mouseY - top()) / scale();
        Optional<DollRules.BodyPart> part = DollSections.nearest(px, py);
        if (part.isEmpty()) return super.mouseClicked(mouseX, mouseY, button);
        sent = true;
        pinX = px;
        pinY = py;
        ClientPlayNetworking.send(new DollPickPayload(part.get().ordinal()));
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_ANVIL_LAND, 1.8f, 0.6f));
        client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.BLOCK_GRASS_BREAK, 0.7f, 0.9f));
        return true;
    }

    @Override
    public void close() {
        if (!sent) { sent = true; ClientPlayNetworking.send(new DollPickPayload(-1)); }
        super.close();
    }
}
