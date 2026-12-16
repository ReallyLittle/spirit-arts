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
    public static final SoundEvent GAMBLE_SPIN = register("gamble_spin");
    public static final SoundEvent GAMBLE_REACH = register("gamble_reach");
    public static final SoundEvent JACKPOT = register("jackpot");
    public static final SoundEvent WHEEL_TURN = register("wheel_turn");
    public static final SoundEvent MANIFEST = register("manifest");
    public static final SoundEvent SWORD_SLASH = register("sword_slash");
    public static final SoundEvent STRAIN_CRACK = register("strain_crack");
    public static final SoundEvent INFINITY_THUD = register("infinity_thud");
    public static final SoundEvent RED_FIRE = register("red_fire");
    public static final SoundEvent RED_BURST = register("red_burst");
    public static final SoundEvent PURPLE_CHARGE = register("purple_charge");
    public static final SoundEvent PURPLE_FIRE = register("purple_fire");
    public static final SoundEvent BLUE_DASH = register("blue_dash");
    public static final SoundEvent FEVER_MUSIC = register("fever_music");
    public static final SoundEvent SHUTTER_SLAM = register("shutter_slam");
    public static final SoundEvent TRAIN_RUSH = register("train_rush");
    public static final SoundEvent GAMBLE_BUST = register("gamble_bust");
    public static final SoundEvent JACKPOT_HEAL = register("jackpot_heal");
    public static final SoundEvent PACHINKO_HIT = register("pachinko_hit");
    public static final SoundEvent BARRIER_ON = register("barrier_on");
    public static final SoundEvent BARRIER_OFF = register("barrier_off");
    public static final SoundEvent BARRIER_BLOCK = register("barrier_block");
    public static final SoundEvent SOUL_STRIKE = register("soul_strike");
    public static final SoundEvent DOME_WINDUP = register("dome_windup");
    public static final SoundEvent DOME_EXPAND = register("dome_expand");
    public static final SoundEvent DOME_CLOSE = register("dome_close");
    public static final SoundEvent DOME_SHATTER = register("dome_shatter");
    public static final SoundEvent WALL_CRACK = register("wall_crack");
    public static final SoundEvent SIMPLE_DOMAIN_UP = register("simple_domain_up");
    public static final SoundEvent SIMPLE_DOMAIN_BREAK = register("simple_domain_break");

    private static SoundEvent register(String name) {
        Identifier id = SpiritArts.id(name);
        return Registry.register(Registries.SOUND_EVENT, id, SoundEvent.of(id));
    }

    public static void init() {}
}
