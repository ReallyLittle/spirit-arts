package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.ability.NumberText;
import dev.spiritarts.client.ClientDefinitions;
import dev.spiritarts.network.ClientInfo;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Map;

/** The technique page: header, description, the three abilities and the dome. */
final class TechniqueTab implements ScreenTab {
    static final Identifier DIVIDER = SpiritArts.id("screen/divider");
    private static final int DESCRIPTION_LINES = 3;

    private final TechniqueScreen screen;

    TechniqueTab(TechniqueScreen screen) { this.screen = screen; }

    @Override public Text title() { return Text.translatable("screen.spiritarts.tab.technique"); }

    @Override public Identifier icon() {
        ClientInfo.Technique t = screen.shownTechnique();
        return t != null ? t.icon() : SpiritArts.id("icon/technique/spatial_manipulation");
    }

    @Override
    public void render(DrawContext ctx, int x, int y, int w, int h, int mouseX, int mouseY, float delta) {
        TextRenderer tr = screen.font();
        TechniqueScreenLayout.Layout l = screen.layout();
        int left = x + 8, inner = w - 16;
        ClientInfo.Technique t = screen.shownTechnique();
        if (t == null) {
            List<OrderedText> lines = tr.wrapLines(Text.translatable("screen.spiritarts.none_available"), inner);
            for (int i = 0; i < lines.size(); i++) ctx.drawText(tr, lines.get(i), left, y + 40 + i * 10, Rows.NAME, false);
            return;
        }

        // header + description
        ctx.drawGuiTexture(t.icon(), left, l.rowY()[0] + 2, 16, 16);
        ctx.drawText(tr, AbilityText.technique(t.id()), left + 20, l.rowY()[0] + 6, Rows.NAME, false);
        String desc = Rows.tr(AbilityText.key("technique", t.id()) + ".desc");
        List<OrderedText> lines = tr.wrapLines(Text.literal(desc), inner);
        for (int i = 0; i < Math.min(DESCRIPTION_LINES, lines.size()); i++) {
            ctx.drawText(tr, lines.get(i), left, l.rowY()[0] + 24 + i * 10, Rows.SUMMARY, false);
        }
        ctx.drawGuiTexture(DIVIDER, left, y + TechniqueScreenLayout.CONTENT_TOP - 6, inner, 2);

        // abilities
        for (int i = 0; i < t.abilities().size() && i < 3; i++) {
            ClientInfo.Ability a = ClientDefinitions.ability(t.abilities().get(i));
            if (a == null) continue;
            String key = AbilityText.key("ability", a.id());
            String stats = DescriptionFormatter.fill(Rows.tr(a.toggle()
                    ? "screen.spiritarts.stats.toggle" : "screen.spiritarts.stats.cost"), a.placeholders());
            String summary = DescriptionFormatter.fill(Rows.tr(key + ".summary"), a.placeholders());
            Text name = AbilityText.ability(a.id());
            if (Rows.draw(ctx, tr, a.icon(), name, stats, summary, Rows.SUMMARY, left, l.rowY()[i + 1], inner, mouseX, mouseY)) {
                screen.showTooltip(Rows.tooltip(tr, name, stats,
                        DescriptionFormatter.fill(Rows.tr(key + ".desc"), a.placeholders())));
            }
        }

        // dome
        ClientInfo.Dome d = ClientDefinitions.dome(t.domeId());
        if (d != null) {
            Map<String, String> values = Map.of("percent", NumberText.of(d.seCostFraction() * 100));
            String stats = DescriptionFormatter.fill(Rows.tr("screen.spiritarts.stats.dome"), values);
            Text name = AbilityText.dome(d.id());
            if (Rows.draw(ctx, tr, d.icon(), name, stats, Rows.tr("screen.spiritarts.locked"), Rows.LOCKED,
                    left, l.rowY()[4], inner, mouseX, mouseY)) {
                screen.showTooltip(Rows.tooltip(tr, name, stats,
                        DescriptionFormatter.fill(Rows.tr(AbilityText.key("dome", d.id()) + ".desc"), values)));
            }
        }
    }
}
