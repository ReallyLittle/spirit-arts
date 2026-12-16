package dev.spiritarts.ability.doll;

/** Straw Doll's numbers and decisions: what each part of the doll does, how long blood stays fresh. */
public final class DollRules {
    public enum BodyPart { HEAD, TORSO, ARM, LEG }

    public enum Outcome { OK, NO_NAIL, NO_PIECE, STALE, TARGET_GONE }

    /** What a nail in one part of the doll does to the linked enemy. Ticks are durations; drain is a share of max SE. */
    public record PartEffect(float damage, int blindTicks, int nauseaTicks, float seDrainFraction, int disarmTicks,
                             int stunTicks) {}

    /** A piece of the enemy links them for 3 minutes. */
    public static final int FRESH_TICKS = 3 * 60 * 20;
    /** Time to choose a part on the doll. */
    public static final int PICK_TICKS = 8 * 20;

    private DollRules() {}

    public static PartEffect effect(BodyPart part) {
        return switch (part) {
            case HEAD -> new PartEffect(6f, 60, 100, 0f, 0, 0);
            case TORSO -> new PartEffect(9f, 0, 0, 0.25f, 0, 0);
            case ARM -> new PartEffect(4f, 0, 0, 0f, 80, 0);
            case LEG -> new PartEffect(4f, 0, 0, 0f, 0, 60);
        };
    }

    public static boolean fresh(long createdAt, long now) { return now - createdAt < FRESH_TICKS; }

    public static Outcome check(boolean hasNail, boolean hasPiece, boolean fresh, boolean targetFound) {
        if (!hasNail) return Outcome.NO_NAIL;
        if (!hasPiece) return Outcome.NO_PIECE;
        if (!fresh) return Outcome.STALE;
        if (!targetFound) return Outcome.TARGET_GONE;
        return Outcome.OK;
    }
}
