package dev.spiritarts.dome.gamble;

/** How a train car rushes in: it starts far off and speeds up until its nose reaches the target. */
public final class TrainRush {
    public static final double START_DISTANCE = 16.0;
    public static final int IMPACT_TICK = 9;
    public static final int GONE_TICK = 26;

    private TrainRush() {}

    /** Distance from the car's nose to the target, {@code tick} ticks after the strike starts. */
    public static double frontDistance(int tick) {
        if (tick >= IMPACT_TICK) return 0.0;
        double t = tick / (double) IMPACT_TICK;
        return START_DISTANCE * (1 - t * t);
    }

    /** Entity yaw (degrees) that turns a model's +Z toward the horizontal direction (dx, dz). */
    public static float yawFacing(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}
