package dev.spiritarts.client.screen;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityText;
import dev.spiritarts.ability.NumberText;
import dev.spiritarts.client.ClientDefinitions;
import dev.spiritarts.client.SpiritKeybinds;
import dev.spiritarts.data.BasicsDefinition;
import dev.spiritarts.network.ClientInfo;
import net.minecraft.client.MinecraftClient;
import dev.spiritarts.client.ClientSpiritState;
import dev.spiritarts.dome.DomeAccess;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Builds the pages the technique screen shows, with every number filled in from the server's definitions. */
final class ScreenPages {
    private ScreenPages() {}

    static final int META = 0x1F4E8C;
    static final int LOCKED = 0x9A1E1E;

    static ScreenPage technique(Text title, ClientInfo.Technique t) {
        List<ScreenPage.Entry> entries = new ArrayList<>();
        for (var abilityId : t.abilities()) {
            ClientInfo.Ability a = ClientDefinitions.ability(abilityId);
            if (a == null) continue;
            String key = AbilityText.key("ability", a.id());
            String meta = fill(a.toggle() ? "screen.spiritarts.stats.toggle" : "screen.spiritarts.stats.cost", a.placeholders());
            entries.add(new ScreenPage.Entry(AbilityText.ability(a.id()), meta, META, summary(key, a.placeholders()), fill(key + ".desc", a.placeholders())));
        }
        ClientInfo.Dome d = ClientDefinitions.dome(t.domeId());
        if (d != null) {
            Map<String, String> values = DomeText.values(d, ClientSpiritState.burnoutTotal,
                    SpiritKeybinds.ULTIMATE.getBoundKeyLocalizedText().getString());
            // Unlocked only for your own technique, once a server admin has unlocked your dome.
            boolean locked = !t.id().equals(ClientSpiritState.techniqueId)
                    || ClientSpiritState.domeState == DomeAccess.State.LOCKED;
            String stats = fill("screen.spiritarts.stats.dome", values);
            String meta = locked ? tr("screen.spiritarts.locked") + " · " + stats : stats;
            entries.add(new ScreenPage.Entry(AbilityText.dome(d.id()), meta, locked ? LOCKED : META,
                    summary(AbilityText.key("dome", d.id()), values), fill(AbilityText.key("dome", d.id()) + ".desc", values)));        } else if (ClientDefinitions.ability(t.domeId()) instanceof ClientInfo.Ability u) {
            // An ultimate ability instead of a dome (Straw Doll's Mass Resonance).
            boolean locked = !t.id().equals(ClientSpiritState.techniqueId)
                    || ClientSpiritState.domeState == DomeAccess.State.LOCKED;
            String stats = tr("screen.spiritarts.stats.ultimate");
            entries.add(new ScreenPage.Entry(AbilityText.ability(u.id()), locked ? tr("screen.spiritarts.locked") + " · " + stats : stats,
                    locked ? LOCKED : META, summary(AbilityText.key("ability", u.id()), u.placeholders()),
                    fill(AbilityText.key("ability", u.id()) + ".desc", u.placeholders())));
        }
        return new ScreenPage(title, AbilityText.technique(t.id()), t.icon(),
                summary(AbilityText.key("technique", t.id()), Map.of()), tr(AbilityText.key("technique", t.id()) + ".desc"), entries);
    }

    static ScreenPage basics() {
        BasicsDefinition b = ClientDefinitions.basics();
        String key = SpiritKeybinds.REINFORCE.getBoundKeyLocalizedText().getString();
        List<ScreenPage.Entry> entries = List.of(
                entry("reinforcement", Map.of(
                        "key", key,
                        "drain", NumberText.of(b.reinforcement().drainPerTick() * 20),
                        "attack", NumberText.of(b.reinforcement().attackBonus()),
                        "reduction", NumberText.of(b.reinforcement().damageReduction() * 100))),
                entry("black_flash", Map.of(
                        "hits", NumberText.of(b.blackFlash().focusHits()),
                        "drain", seconds(b.blackFlash().focusDrainTicks()),
                        "window", seconds(b.blackFlash().baseWindowTicks()),
                        "restore", NumberText.of(b.blackFlash().seRestoreFraction() * 100))),
                entry("in_the_zone", Map.of(
                        "duration", NumberText.of(b.blackFlash().zoneDurationTicks() / 20.0),
                        "per", seconds(b.blackFlash().windowPerChain()),
                        "cap", NumberText.of(b.blackFlash().chainCap()))),
                entry("simple_domain", Map.of(
                        "key", key,
                        "sneak", MinecraftClient.getInstance().options.sneakKey.getBoundKeyLocalizedText().getString(),
                        "radius", NumberText.of(b.simpleDomain().radius()),
                        "drain", NumberText.of(b.simpleDomain().drainPerTick() * 20),
                        "hold", NumberText.of(b.simpleDomain().holdTicks() / 20.0))));
        return new ScreenPage(Text.translatable("screen.spiritarts.basics_title"),
                Text.translatable("screen.spiritarts.basics_name"), SpiritArts.id("icon/basics/reinforcement"),
                tr("screen.spiritarts.basics_hook"), tr("screen.spiritarts.basics_desc"), entries);
    }

    static ScreenPage empty(Text title) {
        return new ScreenPage(title, Text.translatable("screen.spiritarts.none_name"),
                SpiritArts.id("icon/dome/sensory_void"), tr("screen.spiritarts.none_available"), tr("screen.spiritarts.none_available"), List.of());
    }

    private static ScreenPage.Entry entry(String name, Map<String, String> values) {
        String key = "basics.spiritarts." + name;
        return new ScreenPage.Entry(Text.translatable(key), fill(key + ".stats", values), META, summary(key, values), fill(key + ".desc", values));
    }

    /** The one-line summary, or the full text if there is none. */
    private static String summary(String key, Map<String, String> values) {
        return net.minecraft.client.resource.language.I18n.hasTranslation(key + ".summary")
                ? fill(key + ".summary", values) : fill(key + ".desc", values);
    }

    private static String fill(String key, Map<String, String> values) {
        return DescriptionFormatter.fill(tr(key), values);
    }

    private static String tr(String key) {
        return Text.translatable(key).getString();
    }

    /** Short times like 0.15 s keep two decimals; NumberText would round them to 0.2. */
    private static String seconds(double ticks) {
        String s = String.format(Locale.ROOT, "%.2f", ticks / 20.0);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
