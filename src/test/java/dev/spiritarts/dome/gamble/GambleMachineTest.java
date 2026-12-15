package dev.spiritarts.dome.gamble;

import dev.spiritarts.dome.gamble.GambleMachine.*;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GambleMachineTest {
    @Test void effectWeights() {
        assertEquals(Effect.RESERVE_BALLS, GambleMachine.effect(0.00));
        assertEquals(Effect.RESERVE_BALLS, GambleMachine.effect(0.449));
        assertEquals(Effect.SHUTTER_DOORS, GambleMachine.effect(0.45));
        assertEquals(Effect.CONSECUTIVE, GambleMachine.effect(0.86));
    }

    @Test void colourWeights() {
        assertEquals(Colour.GREEN, GambleMachine.colour(0.49));
        assertEquals(Colour.RED, GambleMachine.colour(0.50));
        assertEquals(Colour.GOLD, GambleMachine.colour(0.80));
        assertEquals(Colour.RAINBOW, GambleMachine.colour(0.975));
    }

    @Test void jackpotIsThreeOfAKind() {
        Random r = new Random(1);
        int hits = 0;
        for (int i = 0; i < 5000; i++) {
            Spin s = GambleMachine.spin(r, 0, 0, false, 0);
            if (!s.jackpot()) continue;
            hits++;
            assertTrue(s.a() == s.b() && s.b() == s.c());
            assertTrue(s.a() >= 1 && s.a() <= 7);
            assertNotEquals(Riichi.NONE, s.riichi());
        }
        assertTrue(hits > 100, "hits " + hits);
    }

    @Test void missIsNeverThreeOfAKindAndReachShowsRiichi() {
        Random r = new Random(2);
        int misses = 0, reaches = 0;
        for (int i = 0; i < 2000; i++) {
            Spin s = GambleMachine.spin(r, 0, 0, false, 0);
            if (s.jackpot()) continue;
            misses++;
            assertFalse(s.a() == s.b() && s.b() == s.c());
            boolean reach = s.a() == s.b() || s.b() == s.c() || s.a() == s.c();
            assertEquals(reach, s.riichi() != Riichi.NONE);
            if (reach) reaches++;
        }
        assertTrue(misses > 1000 && reaches > 300, misses + " / " + reaches);
    }
}
