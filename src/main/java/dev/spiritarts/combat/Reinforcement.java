package dev.spiritarts.combat;

import dev.spiritarts.registry.ModParticles;
import dev.spiritarts.data.SpiritDefinitions;
import dev.spiritarts.SpiritArts;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/** Applies / removes the physical-reinforcement attribute modifiers. */
public final class Reinforcement {
    private Reinforcement() {}

    private static final Identifier ATTACK_ID = SpiritArts.id("reinforce_attack");
    private static final Identifier JUMP_ID = SpiritArts.id("reinforce_jump");
    private static final Identifier SAFE_FALL_ID = SpiritArts.id("reinforce_safe_fall");

    public static void update(ServerPlayerEntity player, boolean active) {
        set(player, EntityAttributes.GENERIC_ATTACK_DAMAGE, ATTACK_ID, SpiritDefinitions.current().basics().reinforcement().attackBonus(),
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, active);
        set(player, EntityAttributes.GENERIC_JUMP_STRENGTH, JUMP_ID, SpiritDefinitions.current().basics().reinforcement().jumpBonus(),
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_BASE, active);
        set(player, EntityAttributes.GENERIC_SAFE_FALL_DISTANCE, SAFE_FALL_ID, SpiritDefinitions.current().basics().reinforcement().safeFallBonus(),
                EntityAttributeModifier.Operation.ADD_VALUE, active);

        if (active && player.age % 3 == 0) {
            player.getServerWorld().spawnParticles(ModParticles.REINFORCE_MOTE,
                    player.getX(), player.getY() + 0.9, player.getZ(), 2, 0.35, 0.5, 0.35, 0.01);
        }
    }

    private static void set(ServerPlayerEntity player, RegistryEntry<EntityAttribute> attribute, Identifier id,
                            double value, EntityAttributeModifier.Operation op, boolean active) {
        EntityAttributeInstance instance = player.getAttributeInstance(attribute);
        if (instance == null) return;
        boolean present = instance.hasModifier(id);
        if (active && present && instance.getModifier(id).value() != value) {
            instance.removeModifier(id); // basics.json changed while active
            present = false;
        }
        if (active && !present) {
            instance.addTemporaryModifier(new EntityAttributeModifier(id, value, op));
        } else if (!active && present) {
            instance.removeModifier(id);
        }
    }

    public static float reduceIncoming(float amount) {
        return amount * (1f - SpiritDefinitions.current().basics().reinforcement().damageReduction());
    }
}
