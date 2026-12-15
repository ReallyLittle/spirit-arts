package dev.spiritarts.dome;

/** What the dome slot on the HUD shows, in priority order. */
public final class DomeAccess {
    public enum State { LOCKED, READY, BACKLASH, WINDUP, ACTIVE, BURNOUT }

    private DomeAccess() {}

    public static State state(boolean unlocked, int burnoutTicks, boolean active, boolean windingUp,
                              float seFraction, float costFraction) {
        if (!unlocked) return State.LOCKED;
        if (active) return State.ACTIVE;
        if (burnoutTicks > 0) return State.BURNOUT;
        if (windingUp) return State.WINDUP;
        return seFraction + 1e-6f >= costFraction ? State.READY : State.BACKLASH;
    }

    public static State fromOrdinal(int ordinal) {
        State[] v = State.values();
        return ordinal >= 0 && ordinal < v.length ? v[ordinal] : State.LOCKED;
    }
}
