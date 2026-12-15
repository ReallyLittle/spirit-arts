package dev.spiritarts.dome;

import java.util.Optional;

/** When a raised Simple Domain breaks. */
public final class SimpleDomainRules {
    /** How far (blocks) the feet may drift from the anchor before it counts as stepping out. */
    public static final double MOVE_TOLERANCE = 0.3;

    public enum Break { MOVED, LEFT_GROUND, NO_SE, WORN_DOWN }

    private SimpleDomainRules() {}

    public static Optional<Break> breaks(double movedFromAnchor, boolean onGround, float se, int heldUnderPressure, int maxHold) {
        if (movedFromAnchor > MOVE_TOLERANCE) return Optional.of(Break.MOVED);
        if (!onGround) return Optional.of(Break.LEFT_GROUND);
        if (se <= 0f) return Optional.of(Break.NO_SE);
        if (heldUnderPressure >= maxHold) return Optional.of(Break.WORN_DOWN);
        return Optional.empty();
    }

    /** A more refined dome breaks a Simple Domain faster. */
    public static int maxHold(int holdTicks, float refinement) {
        return Math.round(holdTicks / Math.max(0.01f, refinement));
    }

    /** Simple Domain goes up only on the ground, off cooldown, with SE to spend, and not while paralysed. */
    public static boolean canRaise(boolean onGround, boolean coolingDown, boolean hasSe, boolean overloaded) {
        return onGround && !coolingDown && hasSe && !overloaded;
    }
}
