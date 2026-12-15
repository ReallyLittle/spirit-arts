package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;

/** Straw Doll's effects. Disarmed and Stunned are enforced in SpiritArts.lock and MobEntityMixin; Cursed is a warning. */
public final class DollEffects {
    private DollEffects() {}

    /** A nail in the doll's arm: can't attack, break blocks or use items. */
    public static class Disarmed extends StatusEffect {
        public Disarmed() { super(StatusEffectCategory.HARMFUL, 0x8A6E4B); }
    }

    /** A nail in the doll's leg: can't move or jump. */
    public static class Stunned extends StatusEffect {
        public Stunned() {
            super(StatusEffectCategory.HARMFUL, 0xB8A878);
            var op = EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
            addAttributeModifier(EntityAttributes.GENERIC_MOVEMENT_SPEED, SpiritArts.id("stunned_speed"), -1.0, op);
            addAttributeModifier(EntityAttributes.GENERIC_JUMP_STRENGTH, SpiritArts.id("stunned_jump"), -1.0, op);
            addAttributeModifier(EntityAttributes.GENERIC_FLYING_SPEED, SpiritArts.id("stunned_flying"), -1.0, op);
        }
    }

    /** Someone holds a fresh piece of you: a Straw Doll user can reach you from anywhere. */
    public static class Cursed extends StatusEffect {
        public Cursed() { super(StatusEffectCategory.HARMFUL, 0x9B1C1C); }
    }
}
