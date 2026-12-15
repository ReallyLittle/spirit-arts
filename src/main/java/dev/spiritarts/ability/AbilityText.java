package dev.spiritarts.ability;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Lang keys derived from definition ids: {@code <kind>.<namespace>.<path with / as .>}. */
public final class AbilityText {
    private AbilityText() {}

    public static String key(String kind, Identifier id) {
        return kind + "." + id.getNamespace() + "." + id.getPath().replace('/', '.');
    }

    public static Text ability(Identifier id) { return Text.translatable(key("ability", id)); }
    public static Text technique(Identifier id) { return Text.translatable(key("technique", id)); }
    public static Text dome(Identifier id) { return Text.translatable(key("dome", id)); }
}
