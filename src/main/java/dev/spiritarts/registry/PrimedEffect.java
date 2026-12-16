package dev.spiritarts.registry;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Marker: the fist crackles with black and red; read by combat/BlackFlash. */
public class PrimedEffect extends StatusEffect {
    public PrimedEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0x1A0A0C);
    }
}
