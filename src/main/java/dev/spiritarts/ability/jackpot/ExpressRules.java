package dev.spiritarts.ability.jackpot;

/** Pure rules for Express Line: Hakari rides a train in, then can snap back out. */
public final class ExpressRules {
    private ExpressRules() {}

    /** Ticks one ride (in or back out) takes. */
    public static final int DASH_TICKS = 5;
    /** Blocks per tick you keep moving when the ride ends. */
    public static final double EXIT_SPEED = 0.8;
    /** How many one-block steps a ride climbs. */
    public static final int MAX_STEPS = 2;
    /** How long someone you ran over stays Shutter Strike's target. */
    public static final int COMBO_TICKS = 40;

    public enum Press { DASH, RETURN, BUSY }

    /** A press rides in; inside the return window it snaps back; mid-ride it does nothing. */
    public static Press press(boolean returnWindowOpen, boolean riding) {
        if (riding) return Press.BUSY;
        return returnWindowOpen ? Press.RETURN : Press.DASH;
    }

    /** How far along the line the rider is after {@code tick} ticks (0..1), fast out of the station. */
    public static double progress(int tick) {
        double t = Math.min(1.0, Math.max(0, tick) / (double) DASH_TICKS);
        return 1 - (1 - t) * (1 - t);
    }

    /** The cooldown is skipped on a lucky roll, and always while a won gamble (jackpot) is running. */
    public static boolean lucky(double roll, double chance, boolean jackpot) {
        return jackpot || roll < chance;
    }
}
