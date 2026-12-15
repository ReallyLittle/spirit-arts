package dev.spiritarts.dome.gamble;

/**
 * Idle Death Gamble is all or nothing. Running the machine bleeds you (every spin costs SE, then health), you take
 * more damage while it runs, and a bust (no jackpot) burns you out twice as long. A jackpot makes you a monster.
 */
public final class GlassCannon {
    public static final float SPIN_COST_FRACTION = 0.05f;
    public static final float EMPTY_SPIN_HEALTH = 2f;          // one heart
    public static final float ALL_IN_DAMAGE = 1.5f;
    public static final int EXHAUSTED_TICKS = 20 * 20;
    /** Spins in a domain that runs its full length with no bonus spins. */
    public static final int TYPICAL_SPINS = 7;
    public static final float JACKPOT_ABILITY_DAMAGE = 2f;
    public static final int JACKPOT_PACHINKO_TARGETS = 6;

    public record Cost(float seAfter, float healthLoss) {}

    private GlassCannon() {}

    public static Cost spinCost(float se, float maxSe) {
        float cost = SPIN_COST_FRACTION * maxSe;
        return se >= cost ? new Cost(se - cost, 0) : new Cost(0, EMPTY_SPIN_HEALTH);
    }

    public static float damageTaken(float amount, boolean allIn) { return allIn ? amount * ALL_IN_DAMAGE : amount; }

    public static int bustBurnout(int burnoutTicks) { return burnoutTicks * 2; }

    public static int cooldown(int ticks, boolean jackpot) { return jackpot ? 0 : ticks; }

    public static float abilityDamage(float damage, boolean jackpot) { return jackpot ? damage * JACKPOT_ABILITY_DAMAGE : damage; }

    public static int pachinkoTargets(int targets, boolean jackpot) {
        return jackpot ? Math.max(targets, JACKPOT_PACHINKO_TARGETS) : targets;
    }

    /** Casting Idle Death Gamble again during a jackpot is free. */
    public static float domeCost(float fraction, boolean jackpot) { return jackpot ? 0f : fraction; }
}
