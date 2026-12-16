package dev.spiritarts.adapt;

import dev.spiritarts.adapt.AdaptationRules.Wheel;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdaptationRulesTest {
    @Test void keysGroupLikeTheShow() {
        assertEquals("fire", AdaptationRules.damageKey("minecraft:lava", null, false));
        assertEquals("fire", AdaptationRules.damageKey("minecraft:on_fire", null, false));
        assertEquals("explosion", AdaptationRules.damageKey("minecraft:player_explosion", "minecraft:creeper", false));
        assertEquals("mob:minecraft:zombie", AdaptationRules.damageKey("minecraft:mob_attack", "minecraft:zombie", true));
        assertEquals("damage:minecraft:arrow", AdaptationRules.damageKey("minecraft:arrow", "minecraft:skeleton", false));
        assertEquals("damage:minecraft:fall", AdaptationRules.damageKey("minecraft:fall", null, false));
    }

    /** Exposes the wheel to one key every tick from {@code start} for {@code ticks} ticks. */
    private static void expose(Wheel w, String key, long start, int ticks) {
        for (long t = start; t < start + ticks; t++) { w.expose(key, t); w.tick(t, false); }
    }

    private static Wheel master(int n) {
        Wheel w = new Wheel();
        for (int i = 0; i < n; i++) w.markMastered("m" + i);
        return w;
    }

    @Test void aFreshWheelIsHorriblySlow() {
        assertEquals(800, AdaptationRules.interval(0, false), "40 s a notch at first");
        assertEquals(60, AdaptationRules.interval(AdaptationRules.MASTERY_MAX, false), "3 s a notch at full mastery");
        assertTrue(AdaptationRules.interval(6, false) < 800 && AdaptationRules.interval(6, false) > 60);
        assertEquals(200, AdaptationRules.interval(0, true), "Full Manifestation turns four times as fast");
        Wheel w = new Wheel();
        expose(w, "fire", 0, 799);
        assertEquals(0, w.notches("fire"));
        expose(w, "fire", 799, 1);
        assertEquals(1, w.notches("fire"));
    }

    @Test void aMasteredWheelTurnsFast() {
        Wheel w = master(AdaptationRules.MASTERY_MAX);
        expose(w, "fire", 0, 240);
        assertEquals(4, w.notches("fire"));
        assertEquals(4, w.turns());
    }

    @Test void eachNotchCutsLittleAtFirstAndMoreLater() {
        assertEquals(0.90f, AdaptationRules.multiplier(1, 0), 1e-6);
        assertEquals(0.75f, AdaptationRules.multiplier(1, AdaptationRules.MASTERY_MAX), 1e-6);
        assertEquals(0.70f, AdaptationRules.multiplier(3, 0), 1e-6);
        assertEquals(0f, AdaptationRules.multiplier(4, 0), 1e-6, "fully adapted is always immune");
    }

    @Test void exposureMustBeSteadierEarly() {
        assertEquals(60, AdaptationRules.window(0));
        assertEquals(100, AdaptationRules.window(AdaptationRules.MASTERY_MAX));
        Wheel w = master(AdaptationRules.MASTERY_MAX);
        w.expose("fire", 0);
        boolean turned = false;
        for (int t = 0; t < 400; t++) turned |= w.tick(t, false);
        assertTrue(turned, "100 ticks of grace beat a 60-tick notch");
        Wheel fresh = new Wheel();
        fresh.expose("fire", 0);
        for (int t = 0; t < 2000; t++) assertFalse(fresh.tick(t, false));
    }

    @Test void finishingANewAdaptationRaisesMasteryOnce() {
        Wheel w = master(AdaptationRules.MASTERY_MAX - 1);
        assertEquals(AdaptationRules.MASTERY_MAX - 1, w.mastery());
        expose(w, "fire", 0, 2000);
        assertEquals(4, w.notches("fire"));
        assertEquals(AdaptationRules.MASTERY_MAX, w.mastery());
        w.onDeath();
        expose(w, "fire", 3000, 2000);
        assertEquals(AdaptationRules.MASTERY_MAX, w.mastery(), "the same thing again doesn't count twice");
    }

    @Test void masterySurvivesDeath() {
        Wheel w = master(5);
        w.onDeath();
        assertEquals(5, w.mastery());
    }

    @Test void adaptsToOneThingAtATimeTheLatest() {
        Wheel w = master(AdaptationRules.MASTERY_MAX);
        for (int t = 0; t < 60; t++) {
            w.expose("fire", t);
            w.expose("damage:minecraft:fall", t);
            w.tick(t, false);
        }
        assertEquals("damage:minecraft:fall", w.current());
        assertEquals(1, w.notches("damage:minecraft:fall"));
        assertEquals(0, w.notches("fire"));
    }

    @Test void fullKeyNeverTurnsAgain() {
        Wheel w = master(AdaptationRules.MASTERY_MAX);
        expose(w, "fire", 0, 1000);
        assertEquals(4, w.notches("fire"));
        assertEquals(4, w.turns());
    }

    @Test void forceTurnsTheLatestRecentKey() {
        Wheel w = new Wheel();
        w.expose("fire", 0);
        w.expose("damage:minecraft:fall", 10);
        assertTrue(w.force(100));
        assertEquals(1, w.notches("damage:minecraft:fall"));
        assertFalse(new Wheel().force(0), "nothing to adapt to");
        Wheel old = new Wheel();
        old.expose("fire", 0);
        assertFalse(old.force(201), "too long ago");
    }

    @Test void listRemembersFewEarlyAndMoreLater() {
        assertEquals(3, AdaptationRules.recentCap(0));
        assertEquals(10, AdaptationRules.recentCap(AdaptationRules.MASTERY_MAX));
        Wheel fresh = new Wheel();
        for (int i = 0; i < 10; i++) fresh.expose("k" + i, i);
        assertEquals(List.of("k9", "k8", "k7"), fresh.recent());
    }

    @Test void listShowsLockedFirstThenNewest() {
        Wheel w = master(AdaptationRules.MASTERY_MAX);
        expose(w, "fire", 0, 1000);
        assertTrue(w.lock("fire"));
        for (int i = 0; i < 12; i++) w.expose("k" + i, 2000 + i);
        List<String> r = w.recent();
        assertEquals("fire", r.get(0));
        assertEquals("k11", r.get(1));
        assertEquals(1 + 10, r.size(), "locked plus the 10 most recent at full mastery");
    }

    @Test void onlyFullAdaptationsCanBeLocked() {
        Wheel w = master(AdaptationRules.MASTERY_MAX);
        expose(w, "fire", 0, 120);
        assertFalse(w.lock("fire"));
        assertFalse(w.lock("nothing"));
    }

    @Test void deathKeepsOnlyLocked() {
        Wheel w = master(AdaptationRules.MASTERY_MAX);
        expose(w, "fire", 0, 1000);
        w.lock("fire");
        w.expose("damage:minecraft:fall", 1500);
        w.onDeath();
        assertEquals(4, w.notches("fire"));
        assertEquals(0, w.notches("damage:minecraft:fall"));
        assertNull(w.current());
    }

    @Test void growthScalesAbilitiesFromWeakToFull() {
        assertEquals(0f, AdaptationRules.growth(0), 1e-6);
        assertEquals(1f, AdaptationRules.growth(AdaptationRules.MASTERY_MAX), 1e-6);
        assertEquals(1f, AdaptationRules.growth(99), 1e-6);
        assertEquals(0.25f, AdaptationRules.scaled(1f, 0.25f, 0), 1e-6);
        assertEquals(1f, AdaptationRules.scaled(1f, 0.25f, AdaptationRules.MASTERY_MAX), 1e-6);
    }
}
