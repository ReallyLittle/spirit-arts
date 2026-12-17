package dev.spiritarts.dome.gamble;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GlassCannonTest {
    @Test void bustDoublesBurnout() {
        assertEquals(2400, GlassCannon.bustBurnout(1200));
    }

    @Test void noGuaranteedJackpotFromSpinCountAlone() {
        assertTrue(GambleOdds.chance(20, GambleMachine.Colour.GREEN, 0, false, 0) < 1.0);
    }

    @Test void aStandoffIsACoinFlip() {
        Random r = new Random(42);
        int runs = 20000, bust = 0;
        for (int i = 0; i < runs; i++) {
            boolean hit = false;
            int streak = 0;
            for (int s = 0; s < StandoffRules.MAX_SPINS && !hit; s++) {
                GambleMachine.Spin spin = GambleMachine.spin(r, s, 0, false, streak);
                streak = spin.consecutiveStreak();
                hit = spin.jackpot();
            }
            if (!hit) bust++;
        }
        double rate = bust / (double) runs;
        assertTrue(rate > 0.45 && rate < 0.55, "bust rate " + rate);
    }

    @Test void jackpotMakesYouAMonster() {
        assertEquals(0, GlassCannon.cooldown(120, true));
        assertEquals(120, GlassCannon.cooldown(120, false));
        assertEquals(14f, GlassCannon.abilityDamage(7f, true), 1e-4);
        assertEquals(6, GlassCannon.pachinkoTargets(3, true));
        assertEquals(3, GlassCannon.pachinkoTargets(3, false));
        assertEquals(0f, GlassCannon.domeCost(1f, true), 1e-4);
        assertEquals(1f, GlassCannon.domeCost(1f, false), 1e-4);
    }
}
