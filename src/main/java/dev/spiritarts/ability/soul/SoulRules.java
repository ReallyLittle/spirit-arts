package dev.spiritarts.ability.soul;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pure rules for Idle Transfiguration (Mahito): who can be grabbed, what reshapes into what, allies, soul damage. */
public final class SoulRules {
    private SoulRules() {}

    public enum Grab { OK, BOSS, TOO_STRONG }

    /** Soul Grab works on any non-boss mob whose max health is at most {@code limit}. */
    public static Grab grab(boolean boss, float maxHealth, float limit) {
        if (boss) return Grab.BOSS;
        return maxHealth > limit ? Grab.TOO_STRONG : Grab.OK;
    }

    public enum Touch { GRAB, RELEASE, NOTHING }

    /** Soul Grab's one button: a mob or player in reach is grabbed; otherwise a head you hold or look at is released. */
    public static Touch touch(boolean livingInReach, boolean headAvailable) {
        if (livingInReach) return Touch.GRAB;
        return headAvailable ? Touch.RELEASE : Touch.NOTHING;
    }

    public enum Shape { BIG, SMALL }

    /** Self-Transfiguration: sneak while turning it on to shrink, otherwise grow. */
    public static Shape shape(boolean sneaking) {
        return sneaking ? Shape.SMALL : Shape.BIG;
    }

    /** Harmless animal → the fighter Reshape turns it into. */
    public static final Map<String, String> RESHAPE = Map.of(
            "minecraft:pig", "minecraft:piglin_brute",
            "minecraft:cow", "minecraft:ravager",
            "minecraft:sheep", "minecraft:vindicator",
            "minecraft:chicken", "minecraft:vex",
            "minecraft:villager", "spiritarts:transfigured_human"); // a person, twisted into something else

    public static Optional<String> reshapeInto(String entityId) {
        return Optional.ofNullable(RESHAPE.get(entityId));
    }

    /** Soul Grab kills a player outright (reshaping their soul) once they're down to {@code killHealth} or less. */
    public static boolean touchKills(float health, float killHealth) {
        return health <= killHealth;
    }

    /** Villagers panic within {@code range} blocks of Mahito or one of his transfigured humans. */
    public static boolean scared(double distanceSq, double range) {
        return distanceSq < range * range;
    }

    /** How many of the oldest allies crumble so one more fits under {@code cap}. */
    public static int toCrumble(int current, int cap) {
        return Math.max(0, current + 1 - cap);
    }

    /** Soul damage lands once every {@code interval} ticks spent inside. */
    public static boolean soulDamageDue(int exposedTicks, int interval) {
        return exposedTicks > 0 && exposedTicks % interval == 0;
    }

    /** Max health taken: 2 (one heart) per {@code stepTicks} inside, never leaving less than {@code floor}. */
    public static float maxHealthLost(int exposedTicks, int stepTicks, float baseMax, float floor) {
        float lost = 2f * (exposedTicks / stepTicks);
        return Math.max(0f, Math.min(lost, baseMax - floor));
    }

    /** Lost max health comes back {@code restoreTicks} after the last soul hit. */
    public static boolean restoreDue(long now, long lastHit, int restoreTicks) {
        return now - lastHit >= restoreTicks;
    }

    /** Of several matching head types (e.g. villager, villager/plains/farmer), the most specific one. */
    public static Optional<String> mostSpecific(List<String> headIds) {
        return headIds.stream().max(Comparator.comparingInt(String::length));
    }
}
