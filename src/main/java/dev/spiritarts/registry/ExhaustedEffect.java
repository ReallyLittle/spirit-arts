package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** After Idle Death Gamble goes bust: weak, slow, and no SE comes back. Regen is blocked in SpiritTicker. */
public class ExhaustedEffect extends StatusEffect {
    public ExhaustedEffect() {
        super(StatusEffectCategory.HARMFUL, 0x5A4A3A);
        var op = EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
        addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, SpiritArts.id("exhausted_speed"), -0.25, op);
        addAttributeModifier(EntityAttributes.GENERIC_ATTACK_DAMAGE, SpiritArts.id("exhausted_attack"), -0.3, op);
    }
}
