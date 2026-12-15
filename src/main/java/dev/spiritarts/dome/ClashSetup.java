package dev.spiritarts.dome;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** How a domain clash is set up when a dome is cast into (or against) another. */
public final class ClashSetup {
    private ClashSetup() {}

    /** Two domes clash when their spheres overlap. */
    public static boolean overlaps(double centerDistance, double radiusA, double radiusB) {
        return centerDistance < radiusA + radiusB;
    }

    /**
     * The newer dome holds only what is inside both domes, plus the older dome's caster (the clash is between them).
     */
    public static Set<UUID> nestedTrapped(Set<UUID> newerInRange, Set<UUID> olderTrapped, UUID olderOwner) {
        Set<UUID> out = new HashSet<>(newerInRange);
        out.retainAll(olderTrapped);
        out.add(olderOwner);
        return out;
    }
}
