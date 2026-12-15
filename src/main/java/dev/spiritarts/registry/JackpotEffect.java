package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/**
 * Idle Death Gamble's jackpot: endless SE and a body that heals itself (handled in {@code Fever}). Faster on your feet
 * and with your fists.
 */
public class JackpotEffect extends StatusEffect {
    public JackpotEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0xFFC83D);
        var op = EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, SpiritArts.id("jackpot_speed"), 0.4, op);
        addAttributeModifier(EntityAttributes.GENERIC_ATTACK_SPEED, SpiritArts.id("jackpot_attack_speed"), 0.5, op);
        addAttributeModifier(EntityAttributes.GENERIC_ATTACK_DAMAGE, SpiritArts.id("jackpot_attack"), 0.5, op);
        addAttributeModifier(EntityAttributes.GENERIC_STEP_HEIGHT, SpiritArts.id("jackpot_step"), 0.5, EntityAttributeModifier.Operation.ADD_VALUE);
    }
}
