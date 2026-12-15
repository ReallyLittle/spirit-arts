package dev.spiritarts.dome;

/** Why a dome ended. */
public enum CloseReason {
    TIMEOUT, CLOSED_EARLY, BROKEN_FROM_OUTSIDE, LOST_CLASH, CASTER_DOWN, CASTER_LEFT, RULE, SERVER_STOP,
    /** Idle Death Gamble hit three of a kind: the dome vanishes and the technique is not burnt out. */
    JACKPOT;

    public enum Event { DIED, DISCONNECTED, CHANGED_DIMENSION }

    public static CloseReason forCasterEvent(Event e) {
        return e == Event.DIED ? CASTER_DOWN : CASTER_LEFT;
    }

    /** Every ending burns the technique out except the server shutting down and a jackpot. */
    public boolean startsBurnout() {
        return this != SERVER_STOP && this != JACKPOT;
    }
}
