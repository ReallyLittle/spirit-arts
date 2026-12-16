package dev.spiritarts.ability.spatial;

import dev.spiritarts.ability.spatial.StrainRules.State;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StrainRulesTest {
    private static final State ZERO = new State(0f, 0, 0);

    @Test void fillingStrainMakesYouStrained() {
        State s = StrainRules.add(StrainRules.add(ZERO, 95f), 10f);
        assertTrue(StrainRules.strained(s));
        assertEquals(40f, s.strain(), 1e-4);
        assertEquals(300, s.strainedTicks());
    }

    @Test void decayWaitsThenDrains() {
        State s = StrainRules.add(ZERO, 30f);
        for (int i = 0; i < 60; i++) s = StrainRules.tick(s);
        assertEquals(30f, s.strain(), 1e-4);
        s = StrainRules.tick(s);
        assertEquals(29.9f, s.strain(), 1e-4);
        for (int i = 0; i < 1000; i++) s = StrainRules.tick(s);
        assertEquals(0f, s.strain(), 1e-4);
    }

    @Test void strainedLocksAbilitiesFor15Seconds() {
        State s = StrainRules.add(ZERO, 100f);
        for (int i = 0; i < 299; i++) s = StrainRules.tick(s);
        assertTrue(StrainRules.strained(s));
        s = StrainRules.tick(s);
        assertFalse(StrainRules.strained(s));
    }

    @Test void strainDoesNotDecayWhileStrained() {
        State s = StrainRules.add(ZERO, 100f);
        for (int i = 0; i < 200; i++) s = StrainRules.tick(s);
        assertEquals(40f, s.strain(), 1e-4);
    }

    @Test void purpleTwiceThenCrack() {
        State s = StrainRules.add(StrainRules.add(ZERO, StrainRules.PURPLE), StrainRules.PURPLE);
        assertFalse(StrainRules.strained(s));
        assertTrue(StrainRules.strained(StrainRules.add(s, StrainRules.PURPLE)));
        assertTrue(StrainRules.strained(StrainRules.add(StrainRules.add(ZERO, StrainRules.DOME), StrainRules.PURPLE)));
    }

    @Test void gainsWhileStrainedDoNothing() {
        State s = StrainRules.add(ZERO, 100f);
        assertEquals(s, StrainRules.add(s, 50f));
    }
}
