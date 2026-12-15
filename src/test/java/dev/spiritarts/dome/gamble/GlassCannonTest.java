package dev.spiritarts.dome.gamble;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class GlassCannonTest {
    @Test void eachSpinCostsFivePercentSe() {
        GlassCannon.Cost c = GlassCannon.spinCost(100, 100);
        assertEquals(95, c.seAfter(), 1e-4);
        assertEquals(0, c.healthLoss(), 1e-4);
    }

    @Test void anEmptyBarPaysWithAHeart() {
        GlassCannon.Cost c = GlassCannon.spinCost(2, 100);
        assertEquals(0, c.seAfter(), 1e-4);
        assertEquals(2f, c.healthLoss(), 1e-4);
    }

    @Test void allInTakesHalfAgainDamage() {
        assertEquals(15f, GlassCannon.damageTaken(10f, true), 1e-4);
        assertEquals(10f, GlassCannon.damageTaken(10f, false), 1e-4);
    }

    @Test void bustDoublesBurnout() {
        assertEquals(2400, GlassCannon.bustBurnout(1200));
    }

    @Test void noGuaranteedJackpotFromSpinCountAlone() {
        assertTrue(GambleOdds.chance(20, GambleMachine.Colour.GREEN, 0, false, 0) < 1.0);
    }

    @Test void aboutOneDomainInFiveGoesBust() {
        Random r = new Random(42);
        int runs = 20000, bust = 0;
        for (int i = 0; i < runs; i++) {
            boolean hit = false;
            int streak = 0;
            for (int s = 0; s < GlassCannon.TYPICAL_SPINS && !hit; s++) {
                GambleMachine.Spin spin = GambleMachine.spin(r, s, 0, false, streak);
                streak = spin.consecutiveStreak();
                hit = spin.jackpot();
            }
            if (!hit) bust++;
        }
        double rate = bust / (double) runs;
        assertTrue(rate > 0.15 && rate < 0.27, "bust rate " + rate);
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
