package dev.spiritarts.client;

import dev.spiritarts.network.OpenTechniqueScreenPayload;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** What the roll screen knows: each character's tier, odds and holder, and where the roll landed. */
public final class ClientRoll {
    private ClientRoll() {}

    public static List<OpenTechniqueScreenPayload.Entry> entries = List.of();
    @Nullable public static Identifier result;

    @Nullable
    public static OpenTechniqueScreenPayload.Entry entry(Identifier technique) {
        for (var e : entries) if (e.technique().equals(technique.toString())) return e;
        return null;
    }
}
