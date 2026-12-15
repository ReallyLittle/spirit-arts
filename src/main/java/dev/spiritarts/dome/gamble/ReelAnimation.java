package dev.spiritarts.dome.gamble;

/**
 * Three reels of the digits 1–7 that scroll and stop left to right on their targets.
 *
 * <p>Adapted from Casino Rocket's {@code SlotMachineScreen} reel strip (MIT, Copyright (c) 2025 AndresPR): constant
 * scroll speed, a staggered stop timer per reel, and a snap onto the target symbol when the timer runs out. Stop times
 * are shortened to fit the domain's 4-second spins.
 */
public final class ReelAnimation {
    public static final int[] STOP_TICKS = {24, 30, 38};
    /** On a reach the last reel keeps spinning, slowing down, for suspense. */
    public static final int REACH_STOP = 64;
    private static final int SLOW_TICKS = 18;
    private static final float SPEED = 0.75f; // digits per tick
    private static final int DIGITS = 7;

    private final float[] pos = new float[3];
    private final int[] timer = new int[3];
    private final int[] target = {1, 1, 1};
    private final boolean[] spinning = new boolean[3];

    public void start(int a, int b, int c) { start(a, b, c, false); }

    public void start(int a, int b, int c, boolean reach) {
        int[] t = {a, b, c};
        for (int r = 0; r < 3; r++) {
            target[r] = t[r];
            timer[r] = r == 2 ? stopTick(reach) : STOP_TICKS[r];
            spinning[r] = true;
        }
    }

    /** When the last reel stops. */
    public static int stopTick(boolean reach) { return reach ? REACH_STOP : STOP_TICKS[2]; }

    private float speed(int reel) {
        return timer[reel] < SLOW_TICKS ? SPEED * Math.max(0.12f, timer[reel] / (float) SLOW_TICKS) : SPEED;
    }

    public void tick() {
        for (int r = 0; r < 3; r++) {
            if (!spinning[r]) continue;
            pos[r] = (pos[r] + speed(r)) % DIGITS;
            if (--timer[r] <= 0) {
                pos[r] = target[r] - 1;
                spinning[r] = false;
            }
        }
    }

    public boolean spinning(int reel) { return spinning[reel]; }

    public boolean anySpinning() { return spinning[0] || spinning[1] || spinning[2]; }

    /** The digit showing in the middle of the reel window. */
    public int digit(int reel) { return 1 + ((int) Math.floor(pos[reel])) % DIGITS; }

    /** How far (0..1 of a digit) the reel has scrolled past {@link #digit}, for smooth drawing. */
    public float offset(int reel, float partialTick) {
        if (!spinning[reel]) return 0f;
        float p = pos[reel] + speed(reel) * partialTick;
        return p - (float) Math.floor(p);
    }
}
