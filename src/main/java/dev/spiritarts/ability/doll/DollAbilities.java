package dev.spiritarts.ability.doll;

import dev.spiritarts.SpiritArts;
import dev.spiritarts.ability.AbilityType;
import dev.spiritarts.ability.AbilityTypes;
import dev.spiritarts.entity.NailEntity;
import dev.spiritarts.registry.ModItems;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/** Ability types used by the Straw Doll technique. */
public final class DollAbilities {
    private DollAbilities() {}

    /** Throw a nail and hammer it in flight. A hit draws blood. */
    public static final AbilityType<DollParams.HammerFlick> HAMMER_FLICK = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("hammer_flick"), DollParams.HammerFlick.CODEC, (caster, data, a) -> {
                if (!caster.isCreative() && !caster.getMainHandStack().isOf(ModItems.NAIL)) {
                    caster.sendMessage(Text.translatable("message.spiritarts.doll.no_nail").formatted(Formatting.RED), true);
                    return false;
                }
                if (!caster.isCreative()) caster.getMainHandStack().decrement(1);
                NailEntity nail = new NailEntity(caster.getWorld(), caster, a.params().damage());
                nail.setVelocity(caster, caster.getPitch(), caster.getYaw(), 0f, a.params().speed(), 0.5f);
                caster.getWorld().spawnEntity(nail);
                caster.getWorld().playSound(null, caster.getX(), caster.getY(), caster.getZ(), SoundEvents.BLOCK_ANVIL_PLACE,
                        SoundCategory.PLAYERS, 0.5f, 1.8f);
                caster.swingHand(net.minecraft.util.Hand.MAIN_HAND, true);
                return true;
            }, DollParams.HammerFlick::placeholders));

    /** The doll screen: nail the linked enemy where you choose. */
    public static final AbilityType<DollParams.Resonance> RESONANCE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("resonance"), DollParams.Resonance.CODEC,
            (caster, data, a) -> Resonance.start(caster, a, false), p -> DollParams.parts()));

    /** Ultimate: every fresh piece you carry resonates at once. */
    public static final AbilityType<DollParams.MassResonance> MASS_RESONANCE = AbilityTypes.register(new AbilityType<>(
            SpiritArts.id("mass_resonance"), DollParams.MassResonance.CODEC,
            (caster, data, a) -> Resonance.start(caster, a, true), DollParams.MassResonance::placeholders));

    public static void init() {}
}
