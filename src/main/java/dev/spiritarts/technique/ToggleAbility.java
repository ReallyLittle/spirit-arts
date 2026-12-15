package dev.spiritarts.technique;

import dev.spiritarts.energy.SpiritData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * A sustained ability: {@link #seCost()} is paid on activation, then {@link #drainPerTick()}
 * every tick while active. The cooldown starts when it turns off (manually or from running dry).
 */
public abstract class ToggleAbility extends Ability {
    private final float drainPerTick;

    protected ToggleAbility(Identifier id, float activationCost, float drainPerTick, int cooldownTicks) {
        super(id, activationCost, cooldownTicks);
        this.drainPerTick = drainPerTick;
    }

    public final float drainPerTick() { return drainPerTick; }

    @Override
    public final boolean isToggle() { return true; }

    @Override
    public final boolean activate(ServerPlayerEntity caster, SpiritData data) {
        return onEnable(caster, data);
    }

    /** @return false to refuse turning on. */
    protected abstract boolean onEnable(ServerPlayerEntity caster, SpiritData data);

    /** Runs every server tick while active (after the drain was paid). */
    public abstract void onTick(ServerPlayerEntity caster, SpiritData data);

    /** Runs when turned off for any reason, including logout and death. */
    public abstract void onDisable(ServerPlayerEntity caster, SpiritData data);
}
