package dev.spiritarts.dome.gamble;

/**
 * The Idle Death Gamble standoff: Hakari and one enemy, frozen 14 blocks apart in a white arena, watching at most five
 * spins while two trains rush past. The arena's line runs along x through the origin; the trains run in lanes at
 * z = +/-{@link #LANE}.
 */
public final class StandoffRules {
    public static final int MAX_SPINS = 5;
    public static final double HALF_GAP = 7.0, LANE = 4.0, DRIFT = 0.3, CENTER_Y = 100.0;
    /** Blocks per second, and how far each way a train runs before it loops back into the white. */
    public static final double TRAIN_SPEED = 70.0, TRAIN_HALF_RUN = 110.0;

    public record Spot(double x, double z, float yaw) {}

    private StandoffRules() {}

    /** Hakari's spot, looking along +x at the enemy. */
    public static Spot casterSpot() { return new Spot(-HALF_GAP, 0, -90f); }

    /** The enemy's spot, looking along -x at Hakari. */
    public static Spot targetSpot() { return new Spot(HALF_GAP, 0, 90f); }

    /** The machine ran out of spins without three of a kind. */
    public static boolean bustAfter(int spins, boolean jackpot) { return !jackpot && spins >= MAX_SPINS; }

    /** Moved far enough from their spot that the server puts them back. */
    public static boolean drifted(double dx, double dy, double dz) { return dx * dx + dy * dy + dz * dz > DRIFT * DRIFT; }

    /** Where a train's nose is after {@code seconds}: it runs end to end, then loops. */
    public static double trainX(double seconds, boolean forward) {
        double run = 2 * TRAIN_HALF_RUN;
        double along = ((seconds * TRAIN_SPEED) % run + run) % run;
        return forward ? -TRAIN_HALF_RUN + along : TRAIN_HALF_RUN - along;
    }
}
