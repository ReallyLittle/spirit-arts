package dev.spiritarts.ability;

import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Registry of ability types. Register during mod initialization. */
public final class AbilityTypes {
    private AbilityTypes() {}

    private static final Map<Identifier, AbilityType<?>> TYPES = new HashMap<>();

    public static <P> AbilityType<P> register(AbilityType<P> type) {
        if (TYPES.putIfAbsent(type.id(), type) != null) {
            throw new IllegalStateException("Duplicate ability type: " + type.id());
        }
        return type;
    }

    @Nullable
    public static AbilityType<?> get(Identifier id) {
        return TYPES.get(id);
    }
}
