package dev.spiritarts.progression;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Learn by playing: which first-time hints and goals exist, and when they fire. Pure rules. */
public final class GuideRules {
    private GuideRules() {}

    public static final List<String> HINTS = List.of(
            "start", "primed", "black_flash", "burnout",
            "infinity", "strain", "strained", "six_eyes", "vessel_start",
            "wheel_turn", "wheel_full",
            "gamble", "fever_stack",
            "blood");

    public static final List<String> GOALS = List.of(
            "black_flash", "four_in_a_row", "expansion",
            "not_one_step_closer", "return_to_sender", "erased",
            "the_wheel_turns", "lava_swimmer", "pierce_the_infinite", "full_mastery",
            "fever_pitch", "goes_bust", "jackpot",
            "first_blood", "long_distance_curse", "mass_resonance");

    /** Projectiles to freeze for Not One Step Closer. */
    public static final int FREEZE_TARGET = 10;
    /** Blocks away for Long-Distance Curse. */
    public static final double CURSE_DISTANCE = 50;
    /** Targets for the Mass Resonance goal. */
    public static final int MASS_TARGETS = 3;

    /** Marks a hint as seen. @return true only the first time, and only for a known hint */
    public static boolean firstTime(Set<String> seen, String hint) {
        return HINTS.contains(hint) && seen.add(hint);
    }

    /** Adds one to a saved counter. @return true exactly when it reaches {@code target} */
    public static boolean bump(Map<String, Integer> counts, String id, int target) {
        int now = counts.merge(id, 1, Integer::sum);
        return now == target;
    }
}
