package dev.spiritarts.technique;

import dev.spiritarts.energy.SpiritData;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * One standard ability of an {@link InnateTechnique}. Cost and cooldown are charged by
 * {@link TechniqueManager} only when {@link #activate} reports success, so implementations
 * just do the effect and return whether it actually fired.
 */
public abstract class Ability {
    private final Identifier id;
    private final float seCost;
    private final int cooldownTicks;

    protected Ability(Identifier id, float seCost, int cooldownTicks) {
        this.id = id;
        this.seCost = seCost;
        this.cooldownTicks = cooldownTicks;
    }

    public final Identifier id() { return id; }
    public final float seCost() { return seCost; }
    public final int cooldownTicks() { return cooldownTicks; }

    /** Translation key: ability.<namespace>.<path with '/' as '.'>. */
    public Text name() {
        return Text.translatable("ability." + id.getNamespace() + "." + id.getPath().replace('/', '.'));
    }

    public boolean isToggle() { return false; }

    /** @return true if the ability fired (SE is spent and the cooldown starts). */
    public abstract boolean activate(ServerPlayerEntity caster, SpiritData data);
}
