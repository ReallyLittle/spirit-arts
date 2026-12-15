package dev.spiritarts.dome.gamble;

import dev.spiritarts.dome.gamble.GambleMachine.Colour;

/** Jackpot chance for one spin. 1 or more means the spin is a guaranteed jackpot. */
public final class GambleOdds {
    public static final double BASE = 0.15, PER_SPIN = 0.05, PER_STACK = 0.03, ODD_BONUS = 0.10;
    public static final int MAX_STACKS = 5, PITY_SPIN = 5, CONSECUTIVE_FOR_JACKPOT = 4;

    private GambleOdds() {}

    /**
     * @param spinIndex        0 for the dome's first spin
     * @param consecutiveStreak Consecutive effects in a row, counting this spin
     */
    public static double chance(int spinIndex, Colour colour, int feverStacks, boolean afterOddJackpot,
                                int consecutiveStreak) {
        if (colour == Colour.RAINBOW || spinIndex >= PITY_SPIN || consecutiveStreak >= CONSECUTIVE_FOR_JACKPOT) return 1.0;
        double colourBonus = switch (colour) { case RED -> 0.05; case GOLD -> 0.15; default -> 0.0; };
        return BASE + PER_SPIN * spinIndex + colourBonus + PER_STACK * Math.min(feverStacks, MAX_STACKS)
                + (afterOddJackpot ? ODD_BONUS : 0.0);
    }
}
