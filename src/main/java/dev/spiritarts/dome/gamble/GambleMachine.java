package dev.spiritarts.dome.gamble;

import java.util.Random;

/** One spin of the Idle Death Gamble machine: an effect, a colour, three digits 1–7, and maybe a reach scenario. */
public final class GambleMachine {
    public enum Effect { RESERVE_BALLS, SHUTTER_DOORS, CONSECUTIVE }
    public enum Colour { GREEN, RED, GOLD, RAINBOW }
    /** Reach (Riichi) scenarios, lowest odds first. */
    public enum Riichi { NONE, TRANSIT_CARD, SEAT_STRUGGLE, POTTY_EMERGENCY, FINAL_TRAIN }

    public record Spin(Effect effect, Colour colour, int a, int b, int c, Riichi riichi, boolean jackpot,
                       int consecutiveStreak) {}

    private GambleMachine() {}

    public static Effect effect(double roll) {
        return roll < 0.45 ? Effect.RESERVE_BALLS : roll < 0.85 ? Effect.SHUTTER_DOORS : Effect.CONSECUTIVE;
    }

    public static Colour colour(double roll) {
        return roll < 0.50 ? Colour.GREEN : roll < 0.80 ? Colour.RED : roll < 0.97 ? Colour.GOLD : Colour.RAINBOW;
    }

    public static Spin spin(Random r, int spinIndex, int feverStacks, boolean afterOddJackpot, int streakBefore) {
        Effect effect = effect(r.nextDouble());
        Colour colour = colour(r.nextDouble());
        int streak = effect == Effect.CONSECUTIVE ? streakBefore + 1 : 0;
        boolean jackpot = r.nextDouble() < GambleOdds.chance(spinIndex, colour, feverStacks, afterOddJackpot, streak);
        if (jackpot) {
            int d = 1 + r.nextInt(7);
            // A hit usually comes through the best scenario (Friday Night Final Train wins over 80% of the time).
            double s = r.nextDouble();
            Riichi riichi = s < 0.45 ? Riichi.FINAL_TRAIN : s < 0.70 ? Riichi.POTTY_EMERGENCY
                    : s < 0.90 ? Riichi.SEAT_STRUGGLE : Riichi.TRANSIT_CARD;
            return new Spin(effect, colour, d, d, d, riichi, true, streak);
        }
        if (r.nextBoolean()) { // reach: two match, the third misses
            int d = 1 + r.nextInt(7);
            int miss = 1 + (d + r.nextInt(6)) % 7; // any digit but d
            double s = r.nextDouble();
            Riichi riichi = s < 0.45 ? Riichi.TRANSIT_CARD : s < 0.75 ? Riichi.SEAT_STRUGGLE
                    : s < 0.95 ? Riichi.POTTY_EMERGENCY : Riichi.FINAL_TRAIN;
            return new Spin(effect, colour, d, d, miss, riichi, false, streak);
        }
        int a = 1 + r.nextInt(7);
        int b = 1 + (a + r.nextInt(6)) % 7;
        int c;
        do { c = 1 + r.nextInt(7); } while (c == a || c == b);
        return new Spin(effect, colour, a, b, c, Riichi.NONE, false, streak);
    }
}
