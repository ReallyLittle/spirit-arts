package dev.spiritarts.ability;

import dev.spiritarts.energy.SpiritData;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * A sustained ability. {@link #activate} turns it on; it then drains SE each tick (paid by TechniqueManager before
 * {@link #onTick}); the cooldown starts when it turns off for any reason.
 */
public interface ToggleBehavior<P> extends AbilityBehavior<P> {
    void onTick(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<P> ability);

    void onDisable(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<P> ability);
}
