package dev.spiritarts.ability;

import dev.spiritarts.energy.SpiritData;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * What an ability does. SE and cooldown are charged by TechniqueManager only when {@link #activate} returns true.
 */
@FunctionalInterface
public interface AbilityBehavior<P> {
    boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<P> ability);

    /** SE this activation costs (checked before, charged after {@link #activate}). */
    default float seCost(ServerPlayerEntity caster, ResolvedAbility<P> ability) { return ability.definition().seCost(); }

    /** Strain this activation adds (Spatial Manipulation's price); 0 for most abilities. */
    default float strainGain(ServerPlayerEntity caster, ResolvedAbility<P> ability) { return ability.definition().strain(); }
}
