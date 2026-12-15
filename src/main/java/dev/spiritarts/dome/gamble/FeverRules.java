package dev.spiritarts.dome.gamble;

/** Rules of the jackpot bonus ("Fever"), from the show. */
public final class FeverRules {
    /** The jackpot song runs 4 minutes 11 seconds, and so does the bonus. */
    public static final int JACKPOT_TICKS = 251 * 20;

    /** What the next dome is like after a jackpot: odd digits raise the odds, even digits speed up the spins. */
    public enum Mode { NORMAL, HIGHER_ODDS, FASTER_SPINS }

    private FeverRules() {}

    /** During the bonus only a single hit of at least your max health kills you. */
    public static boolean survives(float damage, float maxHealth) {
        return damage < maxHealth;
    }

    public static Mode after(int digit) {
        return digit % 2 == 1 ? Mode.HIGHER_ODDS : Mode.FASTER_SPINS;
    }

    public static int spinInterval(int baseTicks, Mode mode) {
        return mode == Mode.FASTER_SPINS ? baseTicks / 2 : baseTicks;
    }
}
