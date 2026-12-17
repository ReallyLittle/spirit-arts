package dev.spiritarts.dome.gamble;

/**
 * The Idle Death Gamble standoff: Hakari and one enemy, frozen 14 blocks apart in a white arena, watching at most five
 * spins while two trains rush past. The arena's line runs along x through the origin; the trains run in lanes at
 * z = +/-{@link #LANE}.
 */
public final class StandoffRules {
    public static final int MAX_SPINS = 5;
    public static final double HALF_GAP = 7.0, LANE = 4.0, DRIFT = 0.3, CENTER_Y = 100.0;
    /** Blocks per second, how far each way the trains are drawn (the white fog hides the ends), and one car's length. */
    public static final double TRAIN_SPEED = 70.0, TRAIN_HALF_RUN = 85.0, CAR_LENGTH = 7.2;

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

    /**
     * Each lane is one endless train: cars back to back, always running past. The nose of every car between
     * -{@link #TRAIN_HALF_RUN} and +{@link #TRAIN_HALF_RUN} after {@code seconds}, in order along the direction of travel's
     * tail.
     */
    public static double[] carNoses(double seconds, boolean forward) {
        double offset = ((seconds * TRAIN_SPEED) % CAR_LENGTH + CAR_LENGTH) % CAR_LENGTH;
        int n = (int) Math.floor((2 * TRAIN_HALF_RUN - offset) / CAR_LENGTH) + 1;
        double[] noses = new double[n];
        for (int k = 0; k < n; k++) {
            noses[k] = forward ? -TRAIN_HALF_RUN + offset + k * CAR_LENGTH : TRAIN_HALF_RUN - offset - k * CAR_LENGTH;
        }
        return noses;
    }
}
