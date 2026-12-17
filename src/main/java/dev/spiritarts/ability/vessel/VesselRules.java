package dev.spiritarts.ability.vessel;

import java.util.List;
import java.util.OptionalInt;

/** Pure rules for the Vessel (Yuji / Sukuna): eating fingers, unlocks, the world cap, Black Flash. */
public final class VesselRules {
    private VesselRules() {}

    public static final int MAX_FINGERS = 20;

    public enum Eat { OK, NOT_VESSEL, FULL }

    /** What each finger count awakens (lang key {@code screen.spiritarts.fingers.unlock.<key>}). */
    public record Unlock(int fingers, String key) {}

    public static final List<Unlock> UNLOCKS = List.of(new Unlock(1, "dismantle"), new Unlock(4, "healing"),
            new Unlock(8, "cleave"), new Unlock(12, "flame_arrow"), new Unlock(16, "malevolent_shrine"), new Unlock(20, "takeover"));

    public static Eat eat(boolean vessel, int fingers) {
        if (!vessel) return Eat.NOT_VESSEL;
        return fingers >= MAX_FINGERS ? Eat.FULL : Eat.OK;
    }

    public static boolean unlocked(int fingers, int needed) { return fingers >= needed; }

    /** The smallest requirement above what you have, if any. */
    public static OptionalInt nextUnlock(int fingers, List<Integer> needs) {
        return needs.stream().mapToInt(Integer::intValue).filter(n -> n > fingers).min();
    }

    /** At most 20 fingers exist in a world at once. */
    public static boolean canCreate(int existing) { return existing < MAX_FINGERS; }

    /** Yuji is the show's Black Flash specialist: his timing window is twice as wide. */
    public static float blackFlashWindow(float base, boolean vessel) { return vessel ? base * 2f : base; }

    /** Cleave adapts to its target: a base cut plus a share of their max health, that share capped. */
    public static float cleaveDamage(float targetMaxHealth, float base, float fraction, float bonusCap) {
        return base + Math.min(bonusCap, targetMaxHealth * fraction);
    }

    /** Dismantle slices through blocks no harder than {@code maxHardness}; never unbreakable ones. */
    public static boolean slices(float hardness, float maxHardness) {
        return hardness >= 0f && hardness <= maxHardness;
    }

    /** Sukuna's healing: from 4 fingers, while hurt and with enough energy for a pulse. */
    public static boolean heals(int fingers, float health, float maxHealth, float se, float sePerPulse) {
        return fingers >= 4 && health < maxHealth && se >= sePerPulse;
    }
}
