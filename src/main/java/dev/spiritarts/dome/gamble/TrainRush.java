package dev.spiritarts.dome.gamble;

/** How a train car rushes in: it starts far off and speeds up until its nose reaches the target. */
public final class TrainRush {
    public static final double START_DISTANCE = 22.0;
    public static final int IMPACT_TICK = 22;
    public static final int GONE_TICK = 40;
    public static final double CAR_LENGTH = 7.0, HALF_WIDTH = 1.6, HEIGHT = 3.0;

    private TrainRush() {}

    /** Distance from the car's nose to the target, {@code tick} ticks after the strike starts. */
    public static double frontDistance(int tick) {
        if (tick >= IMPACT_TICK) return 0.0;
        double t = tick / (double) IMPACT_TICK;
        return START_DISTANCE * (1 - t * t);
    }

    /**
     * Whether a point is inside a car whose nose is {@code front} blocks from the target: {@code along} is the
     * distance from the target toward the car's side, {@code across} sideways, {@code up} above the rails.
     */
    public static boolean inCar(double front, double along, double across, double up) {
        return along >= front - 0.3 && along <= front + CAR_LENGTH
                && Math.abs(across) <= HALF_WIDTH && up >= -1.0 && up <= HEIGHT;
    }

    /** Entity yaw (degrees) that turns a model's +Z toward the horizontal direction (dx, dz). */
    public static float yawFacing(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }
}
