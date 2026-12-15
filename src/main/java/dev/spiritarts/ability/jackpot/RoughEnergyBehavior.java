package dev.spiritarts.ability.jackpot;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.ResolvedAbility;
import dev.spiritarts.ability.ToggleBehavior;
import dev.spiritarts.energy.SpiritData;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Hakari's rough, jagged cursed energy: while it's on, your fists hit harder. */
public class RoughEnergyBehavior implements ToggleBehavior<RoughEnergyParams> {
    private static final Identifier MODIFIER = SpiritArts.id("rough_energy");

    @Override
    public boolean activate(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<RoughEnergyParams> ability) {
        EntityAttributeInstance attack = caster.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attack == null) return false;
        attack.removeModifier(MODIFIER);
        attack.addTemporaryModifier(new EntityAttributeModifier(MODIFIER, ability.params().attackBonus(),
                EntityAttributeModifier.Operation.ADD_VALUE));
        return true;
    }

    @Override
    public void onTick(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<RoughEnergyParams> ability) {
        if (caster.age % 5 == 0) {
            caster.getServerWorld().spawnParticles(ParticleTypes.ELECTRIC_SPARK, caster.getX(), caster.getY() + 1.1,
                    caster.getZ(), 2, 0.4, 0.3, 0.4, 0.02);
        }
    }

    @Override
    public void onDisable(ServerPlayerEntity caster, SpiritData data, ResolvedAbility<RoughEnergyParams> ability) {
        EntityAttributeInstance attack = caster.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attack != null) attack.removeModifier(MODIFIER);
    }
}
