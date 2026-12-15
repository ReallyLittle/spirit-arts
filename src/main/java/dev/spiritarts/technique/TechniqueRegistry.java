package dev.spiritarts.technique;

import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Registry of Innate Techniques. Register during mod initialization. */
public final class TechniqueRegistry {
    private TechniqueRegistry() {}

    private static final Map<Identifier, InnateTechnique> TECHNIQUES = new LinkedHashMap<>();

    public static <T extends InnateTechnique> T register(T technique) {
        if (TECHNIQUES.putIfAbsent(technique.id(), technique) != null) {
            throw new IllegalStateException("Duplicate Innate Technique id: " + technique.id());
        }
        return technique;
    }

    @Nullable
    public static InnateTechnique get(Identifier id) {
        return TECHNIQUES.get(id);
    }

    public static Collection<InnateTechnique> all() {
        return Collections.unmodifiableCollection(TECHNIQUES.values());
    }
}
