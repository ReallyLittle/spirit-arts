package dev.spiritarts.dome.gamble;

/**
 * Idle Death Gamble is all or nothing: the cast takes all your SE, a bust (no jackpot) burns you out twice as long
 * and leaves you Exhausted, and a jackpot makes you a monster.
 */
public final class GlassCannon {
    public static final int EXHAUSTED_TICKS = 20 * 20;
    public static final float JACKPOT_ABILITY_DAMAGE = 2f;
    public static final int JACKPOT_PACHINKO_TARGETS = 6;

    private GlassCannon() {}

    public static int bustBurnout(int burnoutTicks) { return burnoutTicks * 2; }

    public static int cooldown(int ticks, boolean jackpot) { return jackpot ? 0 : ticks; }

    public static float abilityDamage(float damage, boolean jackpot) { return jackpot ? damage * JACKPOT_ABILITY_DAMAGE : damage; }

    public static int pachinkoTargets(int targets, boolean jackpot) {
        return jackpot ? Math.max(targets, JACKPOT_PACHINKO_TARGETS) : targets;
    }

    /** Casting Idle Death Gamble again during a jackpot is free. */
    public static float domeCost(float fraction, boolean jackpot) { return jackpot ? 0f : fraction; }
}
