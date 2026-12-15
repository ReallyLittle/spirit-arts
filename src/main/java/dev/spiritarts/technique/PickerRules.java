package dev.spiritarts.technique;

import dev.spiritarts.data.ResolvedTechnique;
import dev.spiritarts.data.SpiritDefinitions;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Pure rules for the technique picker. */
public final class PickerRules {
    private PickerRules() {}

    /**
     * Every player without a (still existing) technique must pick one, unless there is nothing to pick: a broken
     * datapack must never freeze the whole server.
     */
    public static boolean needsPicker(SpiritDefinitions defs, @Nullable ResolvedTechnique current) {
        return current == null && !defs.techniques().isEmpty();
    }

    /** A picking player is let go once their technique resolves (command, fixed pack) or nothing is pickable. */
    public static boolean shouldRelease(SpiritDefinitions defs, boolean isPicking, @Nullable ResolvedTechnique current) {
        return isPicking && (current != null || defs.techniques().isEmpty());
    }

    /** @return an error key, or empty if the choice is allowed */
    public static Optional<String> validateChoice(SpiritDefinitions defs, boolean isPicking, Identifier choice) {
        if (!isPicking) return Optional.of("not_picking");
        if (defs.technique(choice) == null) return Optional.of("unknown_technique");
        return Optional.empty();
    }
}
