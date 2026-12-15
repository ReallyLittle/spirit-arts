package dev.spiritarts.registry;

import dev.spiritarts.SpiritArts;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

/** The mod's own sound events. sounds.json points them at vanilla audio until real recordings exist. */
public final class ModSounds {
    private ModSounds() {}

    public static final SoundEvent AWAKENING_CHIME = register("awakening_chime");
    public static final SoundEvent AWAKENING_RISE = register("awakening_rise");
    public static final SoundEvent REPULSE_BLAST = register("repulse_blast");
    public static final SoundEvent ATTRACT_OPEN = register("attract_open");
    public static final SoundEvent ATTRACT_COLLAPSE = register("attract_collapse");
    public static final SoundEvent BARRIER_ON = register("barrier_on");
    public static final SoundEvent BARRIER_OFF = register("barrier_off");
    public static final SoundEvent BARRIER_BLOCK = register("barrier_block");
    public static final SoundEvent SOUL_STRIKE = register("soul_strike");

    private static SoundEvent register(String name) {
        Identifier id = SpiritArts.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {}
}
