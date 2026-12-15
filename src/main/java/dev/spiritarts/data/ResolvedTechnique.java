package dev.spiritarts.data;

import dev.spiritarts.ability.ResolvedAbility;
import net.minecraft.util.Identifier;

import java.util.List;

/** A technique with its abilities (1 to 3) and its dome fully resolved. */
public record ResolvedTechnique(Identifier id, TechniqueDefinition definition, List<ResolvedAbility<?>> abilities,
                                Identifier domeId, @org.jetbrains.annotations.Nullable DomeDefinition dome,
                                @org.jetbrains.annotations.Nullable ResolvedAbility<?> ultimateAbility) {
    /** Share of max SE the ultimate costs (dome, or an ultimate ability whose params say so). */
    public float ultimateCostFraction() {
        if (dome != null) return dome.seCostFraction();
        return ultimateAbility != null && ultimateAbility.params() instanceof UltimateCost c ? c.seCostFraction() : 0f;
    }

    public boolean hasDrawback(Identifier id) { return definition.drawbacks().contains(id); }

    public ResolvedAbility<?> ability(int index) {
        return abilities.get(Math.floorMod(index, abilities.size()));
    }
}
