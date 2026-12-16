package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;

public final class ModEffects {
    private ModEffects() {}

    public static final RegistryEntry<StatusEffect> IN_THE_ZONE =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("in_the_zone"), new InTheZoneEffect());

    public static final RegistryEntry<StatusEffect> OVERLOADED =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("overloaded"), new OverloadedEffect());

    public static final RegistryEntry<StatusEffect> JACKPOT =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("jackpot"), new JackpotEffect());
    public static final net.minecraft.registry.entry.RegistryEntry<net.minecraft.entity.effect.StatusEffect> EXHAUSTED =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("exhausted"), new ExhaustedEffect());
    public static final RegistryEntry<StatusEffect> DISARMED =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("disarmed"), new DollEffects.Disarmed());
    public static final RegistryEntry<StatusEffect> STUNNED =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("stunned"), new DollEffects.Stunned());
    public static final RegistryEntry<StatusEffect> CURSED =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("cursed"), new DollEffects.Cursed());

    /** Black Flash: full focus, the fist crackles; the next well-timed hit is a Black Flash. */
    public static final RegistryEntry<StatusEffect> PRIMED =
            Registry.registerReference(Registries.STATUS_EFFECT, SpiritArts.id("primed"), new PrimedEffect());

    public static void init() {}
}
