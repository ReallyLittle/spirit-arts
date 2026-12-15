package dev.spiritarts.registry;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Marker buff; its effect (boosted SE regen) is read by SpiritTicker. */
public class InTheZoneEffect extends StatusEffect {
    public InTheZoneEffect() {
        super(StatusEffectCategory.BENEFICIAL, 0xB0122A);
    }
}
