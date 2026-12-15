package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/**
 * Sensory Void's sure-hit: too much information to think. No moving, jumping, attacking, using items or abilities;
 * mobs stop thinking. The blocked actions are enforced in callbacks and MobEntityMixin.
 */
public class OverloadedEffect extends StatusEffect {
    public OverloadedEffect() {
        super(StatusEffectCategory.HARMFUL, 0xD8E4FF);
        var op = EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, SpiritArts.id("overloaded_speed"), -1.0, op);
        addAttributeModifier(EntityAttributes.GENERIC_JUMP_STRENGTH, SpiritArts.id("overloaded_jump"), -1.0, op);
        addAttributeModifier(EntityAttributes.GENERIC_ATTACK_DAMAGE, SpiritArts.id("overloaded_attack"), -1.0, op);
        addAttributeModifier(EntityAttributes.GENERIC_FLYING_SPEED, SpiritArts.id("overloaded_flying"), -1.0, op);
    }
}
