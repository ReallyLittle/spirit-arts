package dev.spiritarts.dome;

import net.minecraft.util.math.Vec3d;

import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Small rules behind a dome's wall, kept apart from the game objects so they can be tested. */
public final class WallRules {
    private WallRules() {}

    /** The wall ignores objects and bosses (armor stands, the Ender Dragon), spectators and creative players. */
    public static boolean ignores(boolean objectOrBoss, boolean spectator, boolean creative) {
        return objectOrBoss || spectator || creative;
    }

    /** A projectile that was on one side of the wall last tick and is on the other side now went through it. */
    public static boolean crosses(boolean wasInside, boolean isInside) {
        return wasInside != isInside;
    }

    /** The first spot along {@code step} (starting at {@code start}) where there is room, within {@code tries}. */
    public static Optional<Vec3d> firstFree(Vec3d start, Vec3d step, int tries, Predicate<Vec3d> free) {
        Vec3d p = start;
        for (int i = 0; i < tries; i++, p = p.add(step)) if (free.test(p)) return Optional.of(p);
        return Optional.empty();
    }

    /** The caster as we already hold them (e.g. while they log out), else looked up by id. */
    public static <P> P owner(P known, Supplier<P> lookup) {
        return known != null ? known : lookup.get();
    }
}
