package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.doll.DollRules;
import dev.spiritarts.ability.doll.DollSections;
import dev.spiritarts.network.DollPickPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.Optional;

/** Resonance: the world dims, the doll comes forward, and you choose where the nail goes. */
public class DollScreen extends Screen {
    private static final Identifier DOLL = SpiritArts.id("textures/gui/straw_doll.png");
    private final String targets;
    private final boolean mass;
    private int age;
    private boolean sent;

    public DollScreen(String targets, boolean mass) {
        super(Text.translatable("screen.spiritarts.doll"));
        this.targets = targets;
        this.mass = mass;
    }

    @Override
    public boolean shouldPause() { return false; }

    private int scale() { return Math.max(1, Math.min(3, (height - 50) / DollSections.HEIGHT)); }
    private int left() { return (width - DollSections.WIDTH * scale()) / 2; }
    private int top() { return (height - DollSections.HEIGHT * scale()) / 2 + 8; }

    private Optional<DollRules.BodyPart> partAt(double mx, double my) {
        int s = scale();
        return DollSections.at((int) Math.floor((mx - left()) / s), (int) Math.floor((my - top()) / s));
    }

    @Override
    public void tick() {
        if (++age >= DollRules.PICK_TICKS) close();
    }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        ctx.fill(0, 0, width, height, 0xC0080404);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int s = scale(), x = left(), y = top();
        ctx.drawTexture(DOLL, x, y, 0, 0, DollSections.WIDTH * s, DollSections.HEIGHT * s,
                DollSections.WIDTH * s, DollSections.HEIGHT * s);
        partAt(mouseX, mouseY).ifPresent(part -> {
            for (int[] r : DollSections.rects(part)) {
                ctx.fill(x + r[0] * s, y + r[1] * s, x + r[2] * s, y + r[3] * s, 0x50FF2020);
            }
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.doll.part."
                    + part.name().toLowerCase()), width / 2, y + DollSections.HEIGHT * s + 4, 0xFFFF5555);
        });
        Text title = Text.translatable(mass ? "screen.spiritarts.doll.mass" : "screen.spiritarts.doll.title", targets)
                .formatted(Formatting.RED, Formatting.BOLD);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, y - 22, 0xFFFFFFFF);
        // How long is left to choose.
        float left = 1f - Math.min(1f, (age + delta) / DollRules.PICK_TICKS);
        int bw = 80, bx = width / 2 - bw / 2, by = y - 10;
        ctx.fill(bx, by, bx + bw, by + 3, 0xFF2A1A10);
        ctx.fill(bx, by, bx + Math.round(bw * left), by + 3, 0xFFD94A3A);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Optional<DollRules.BodyPart> part = partAt(mouseX, mouseY);
        if (part.isPresent() && !sent) {
            sent = true;
            ClientPlayNetworking.send(new DollPickPayload(part.get().ordinal()));
            super.close();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void close() {
        if (!sent) { sent = true; ClientPlayNetworking.send(new DollPickPayload(-1)); }
        super.close();
    }
}
