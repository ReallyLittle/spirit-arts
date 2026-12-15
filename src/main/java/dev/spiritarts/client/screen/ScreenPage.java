package dev.spiritarts.client.screen;

import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One page of the technique screen: a name plate (icon + name) and a scrolling list of entries, each with a heading,
 * an optional line of numbers and a full description. Later projects add Mastery and Vows pages.
 */
public record ScreenPage(Text title, Text name, Identifier icon, String intro, List<Entry> entries) {
    public record Entry(Text heading, @Nullable String meta, int metaColor, String body) {}
}
