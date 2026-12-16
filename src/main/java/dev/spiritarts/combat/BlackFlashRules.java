package dev.spiritarts.combat;

/** Pure Black Flash timing rules: the window after a swing recharges, and the In the Zone chain. */
public final class BlackFlashRules {
    private BlackFlashRules() {}

    /** The zone's level is stored in a status effect amplifier; this keeps it sane. */
    public static final int MAX_CHAIN = 99;

    /** Ticks after full charge in which a hit is a Black Flash; each one in a row adds {@code perChain}, up to {@code cap}. */
    public static float window(int chain, float base, float perChain, int cap) {
        return base + perChain * Math.min(Math.max(chain, 0), cap);
    }

    /** {@code ticksSinceFullCharge} below 0 means the swing hadn't recharged yet. */
    public static boolean inWindow(float ticksSinceFullCharge, float window) {
        return ticksSinceFullCharge >= 0f && ticksSinceFullCharge <= window;
    }

    /** Black Flashes in a row so far: the zone's level plus one, or 0 outside the zone. */
    public static int chain(boolean inZone, int amplifier) {
        return inZone ? amplifier + 1 : 0;
    }

    /** The zone level after landing one more: the new chain minus one. */
    public static int amplifierAfter(int chain) {
        return Math.min(chain, MAX_CHAIN - 1);
    }

    /** The impact sound climbs a little with each one in a row. */
    public static float pitch(int chain, int cap) {
        return 1f + 0.08f * (Math.min(Math.max(chain, 1), cap) - 1);
    }

    // ---- focus: the barrier before a Black Flash is possible

    /** What a hit does: nothing special, a Black Flash, or a primed hit wasted. */
    public enum Outcome { NONE, BLACK_FLASH, FIZZLE }

    /** One more clean (fully charged) hit, capped at the target that primes the fist. */
    public static int addFocus(int focus, int target) {
        return Math.min(focus + 1, target);
    }

    /** Focus drains to nothing if the last clean hit was more than {@code drainTicks} ago. */
    public static int decayed(int focus, long now, long lastCleanHit, int drainTicks) {
        return now - lastCleanHit > drainTicks ? 0 : focus;
    }

    /** Only a primed fist can Black Flash; a primed hit outside the window fizzles. */
    public static Outcome resolve(boolean primed, boolean inWindow) {
        if (!primed) return Outcome.NONE;
        return inWindow ? Outcome.BLACK_FLASH : Outcome.FIZZLE;
    }
}
