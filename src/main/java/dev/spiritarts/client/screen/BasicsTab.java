package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.NumberText;
import dev.spiritarts.client.ClientDefinitions;
import dev.spiritarts.client.SpiritKeybinds;
import dev.spiritarts.data.BasicsDefinition;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/** What every player can do, whatever their technique: Reinforcement, Critical Soul Strike, In the Zone. */
final class BasicsTab implements ScreenTab {
    private final TechniqueScreen screen;

    BasicsTab(TechniqueScreen screen) { this.screen = screen; }

    @Override public Text title() { return Text.translatable("screen.spiritarts.tab.basics"); }
    @Override public Identifier icon() { return SpiritArts.id("icon/basics/reinforcement"); }

    @Override
    public void render(DrawContext ctx, int x, int y, int w, int h, int mouseX, int mouseY, float delta) {
        TextRenderer tr = screen.font();
        TechniqueScreenLayout.Layout l = screen.layout();
        int left = x + 8, inner = w - 16;

        ctx.drawText(tr, Text.translatable("screen.spiritarts.basics_title"), left, l.rowY()[0] + 6, Rows.NAME, false);
        List<OrderedText> lines = tr.wrapLines(Text.translatable("screen.spiritarts.basics_desc"), inner);
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            ctx.drawText(tr, lines.get(i), left, l.rowY()[0] + 24 + i * 10, Rows.SUMMARY, false);
        }
        ctx.drawGuiTexture(TechniqueTab.DIVIDER, left, y + TechniqueScreenLayout.CONTENT_TOP - 6, inner, 2);

        BasicsDefinition b = ClientDefinitions.basics();
        String key = SpiritKeybinds.REINFORCE.getBoundKeyLocalizedText().getString();
        row(ctx, tr, "reinforcement", l.rowY()[1], left, inner, mouseX, mouseY, Map.of(
                "key", key,
                "drain", NumberText.of(b.reinforcement().drainPerTick() * 20),
                "attack", NumberText.of(b.reinforcement().attackBonus()),
                "reduction", NumberText.of(b.reinforcement().damageReduction() * 100)));
        row(ctx, tr, "soul_strike", l.rowY()[2], left, inner, mouseX, mouseY, Map.of(
                "window", seconds(b.soulStrike().windowTicks()),
                "chance", NumberText.of(b.soulStrike().randomChance() * 100),
                "restore", NumberText.of(b.soulStrike().seRestoreFraction() * 100),
                "duration", NumberText.of(b.soulStrike().zoneDurationTicks() / 20.0)));
        row(ctx, tr, "in_the_zone", l.rowY()[3], left, inner, mouseX, mouseY, Map.of(
                "duration", NumberText.of(b.soulStrike().zoneDurationTicks() / 20.0),
                "regen", NumberText.of(b.energy().zoneRegenMultiplier())));
    }

    private void row(DrawContext ctx, TextRenderer tr, String name, int rowY, int left, int inner,
                     int mouseX, int mouseY, Map<String, String> values) {
        String key = "basics.spiritarts." + name;
        Text title = Text.translatable(key);
        String stats = DescriptionFormatter.fill(Rows.tr(key + ".stats"), values);
        String summary = DescriptionFormatter.fill(Rows.tr(key + ".summary"), values);
        if (Rows.draw(ctx, tr, SpiritArts.id("icon/basics/" + name), title, stats, summary, Rows.SUMMARY,
                left, rowY, inner, mouseX, mouseY)) {
            screen.showTooltip(Rows.tooltip(tr, title, stats, DescriptionFormatter.fill(Rows.tr(key + ".desc"), values)));
        }
    }

    /** Short times like 0.15 s keep two decimals; NumberText would round them to 0.2. */
    private static String seconds(double ticks) {
        String s = String.format(Locale.ROOT, "%.2f", ticks / 20.0);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
