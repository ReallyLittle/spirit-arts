package dev.spiritarts.ability.vessel;

/** How many fingers exist in the world (in items, Finger Bearers or eaten). Destroyed ones return to the pool. */
public final class FingerCount {
    private int existing;

    public FingerCount(int existing) { this.existing = Math.max(0, existing); }

    public int existing() { return existing; }

    public boolean tryCreate() {
        if (!VesselRules.canCreate(existing)) return false;
        existing++;
        return true;
    }

    public void lost() { existing = Math.max(0, existing - 1); }
}
