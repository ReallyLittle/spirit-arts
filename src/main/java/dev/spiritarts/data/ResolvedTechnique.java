package dev.spiritarts.data;

import dev.spiritarts.ability.ResolvedAbility;
import net.minecraft.util.Identifier;

import java.util.List;

/** A technique with its abilities (1 to 3) and its dome fully resolved. */
public record ResolvedTechnique(Identifier id, TechniqueDefinition definition, List<ResolvedAbility<?>> abilities,
                                Identifier domeId, DomeDefinition dome) {
    public ResolvedAbility<?> ability(int index) {
        return abilities.get(Math.floorMod(index, abilities.size()));
    }
}
