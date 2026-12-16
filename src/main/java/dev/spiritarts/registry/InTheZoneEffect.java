package dev.spiritarts.registry;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Marker: Black Flashes in a row (the amplifier is the chain minus one); read by combat/BlackFlash. */
public class InTheZoneEffect extends StatusEffect {
    public InTheZoneEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0xB0122A);
    }
}
