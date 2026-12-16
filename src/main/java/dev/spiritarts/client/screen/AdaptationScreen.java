package dev.spiritarts.client.screen;

import dev.spiritarts.adapt.AdaptationRules;
import dev.spiritarts.network.AdaptationListPayload;
import dev.spiritarts.network.AdaptationRequestPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.EntityType;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

/** The wheel's adaptation list: what it has worked on lately and how far along each is. Vanilla-styled. */
public class AdaptationScreen extends Screen {
    private static final int ROW_H = 18, WIDTH = 240;
    private final AdaptationListPayload list;

    public AdaptationScreen(AdaptationListPayload list) {
        super(Text.translatable(list.lockMode() ? "screen.spiritarts.adaptations.lock" : "screen.spiritarts.adaptations"));
        this.list = list;
    }

    private int left() { return (width - WIDTH) / 2; }

    private int top() { return Math.max(30, height / 2 - (list.rows().size() * ROW_H) / 2 - 10); }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int x = left(), y = top();
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, y - 36, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.adaptations.mastery",
                list.mastery(), AdaptationRules.MASTERY_MAX), width / 2, y - 24, 0xF2C744);
        Text hint = Text.translatable(list.lockMode() ? "screen.spiritarts.adaptations.lock_hint" : "screen.spiritarts.adaptations.hint");
        ctx.drawCenteredTextWithShadow(textRenderer, hint, width / 2, y - 12, 0xA0A0A0);
        if (list.rows().isEmpty()) {
            ctx.drawCenteredTextWithShadow(textRenderer, Text.translatable("screen.spiritarts.adaptations.empty"), width / 2, y + 6, 0x808080);
            return;
        }
        for (int i = 0; i < list.rows().size(); i++) {
            AdaptationListPayload.Row r = list.rows().get(i);
            int ry = y + i * ROW_H;
            boolean full = r.notches() >= AdaptationRules.FULL;
            boolean hover = list.lockMode() && full && !r.locked() && mouseX >= x && mouseX < x + WIDTH && mouseY >= ry && mouseY < ry + ROW_H - 2;
            ctx.fill(x, ry, x + WIDTH, ry + ROW_H - 2, hover ? 0x80FFFFFF : 0x60000000);
            int color = r.key().equals(list.current()) && !full ? 0xFFE080 : full ? 0xFFFFFF : 0xC0C0C0;
            Text name = name(r.key());
            if (r.locked()) name = Text.literal("🔒 ").append(name); // fallback-safe: shown as a lock or a box
            ctx.drawTextWithShadow(textRenderer, r.locked() ? Text.translatable("screen.spiritarts.adaptations.locked_row", name(r.key())) : name,
                    x + 5, ry + 4, color);
            for (int n = 0; n < AdaptationRules.FULL; n++) { // four notch pips
                int px = x + WIDTH - 52 + n * 12;
                ctx.fill(px, ry + 4, px + 9, ry + 12, 0xFF202020);
                if (n < r.notches()) ctx.fill(px + 1, ry + 5, px + 8, ry + 11, full ? 0xFFF2C744 : 0xFFB08A2A);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (list.lockMode() && button == 0) {
            int x = left(), y = top();
            int i = (int) Math.floor((mouseY - y) / ROW_H);
            if (mouseX >= x && mouseX < x + WIDTH && i >= 0 && i < list.rows().size()) {
                AdaptationListPayload.Row r = list.rows().get(i);
                if (r.notches() >= AdaptationRules.FULL && !r.locked()) {
                    ClientPlayNetworking.send(new AdaptationRequestPayload(r.key()));
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override public boolean shouldPause() { return false; }

    /** A plain-language name for an adaptation key. */
    public static Text name(String key) {
        if (key.startsWith("mob:")) {
            EntityType<?> type = Registries.ENTITY_TYPE.get(Identifier.of(key.substring(4)));
            return Text.translatable("adapt.spiritarts.mob", type.getName());
        }
        if (key.startsWith("effect:")) {
            var effect = Registries.STATUS_EFFECT.get(Identifier.of(key.substring(7)));
            return effect == null ? Text.literal(key) : effect.getName();
        }
        if (key.startsWith("ability:")) {
            Identifier id = Identifier.of(key.substring(8));
            return Text.translatable("ability." + id.getNamespace() + "." + id.getPath().replace('/', '.'));
        }
        if (key.startsWith("damage:")) {
            Identifier id = Identifier.of(key.substring(7));
            String fallback = id.getPath().replace('_', ' ');
            fallback = Character.toUpperCase(fallback.charAt(0)) + fallback.substring(1);
            return Text.translatableWithFallback("adapt.spiritarts.damage." + id.getPath(), fallback);
        }
        return Text.translatable("adapt.spiritarts." + key);
    }
}
