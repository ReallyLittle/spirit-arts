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

    private static Wheel exposedFor(String key, int ticks) {
        Wheel w = new Wheel();
        for (int t = 0; t < ticks; t++) {
            w.expose(key, t);
            w.tick(t, AdaptationRules.INTERVAL);
        }
        return w;
    }

    @Test void turnsOneNotchEverySixSecondsOfExposure() {
        assertEquals(0, exposedFor("fire", 119).notches("fire"));
        assertEquals(1, exposedFor("fire", 120).notches("fire"));
        Wheel full = exposedFor("fire", 480);
        assertEquals(4, full.notches("fire"));
        assertEquals(4, full.turns());
    }

    @Test void stopsTurningWithoutExposure() {
        Wheel w = new Wheel();
        w.expose("fire", 0);
        boolean turned = false;
        for (int t = 0; t < 400; t++) turned |= w.tick(t, AdaptationRules.INTERVAL);
        assertFalse(turned, "progress stops 5 s after the last exposure, short of a notch");
        assertEquals(0, w.notches("fire"));
    }

    @Test void adaptsToOneThingAtATimeTheLatest() {
        Wheel w = new Wheel();
        for (int t = 0; t < 120; t++) {
            w.expose("fire", t);
            w.expose("damage:minecraft:fall", t);
            w.tick(t, AdaptationRules.INTERVAL);
        }
        assertEquals("damage:minecraft:fall", w.current());
        assertEquals(1, w.notches("damage:minecraft:fall"));
        assertEquals(0, w.notches("fire"));
    }

    @Test void fullKeyNeverTurnsAgain() {
        Wheel w = exposedFor("fire", 480);
        for (int t = 480; t < 1000; t++) { w.expose("fire", t); w.tick(t, AdaptationRules.INTERVAL); }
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

    @Test void damageMultiplierPerNotch() {
        assertEquals(1f, AdaptationRules.multiplier(0), 1e-6);
        assertEquals(0.5f, AdaptationRules.multiplier(2), 1e-6);
        assertEquals(0f, AdaptationRules.multiplier(4), 1e-6);
    }

    @Test void listShowsLockedFirstThenNewest() {
        Wheel w = exposedFor("fire", 480);
        assertTrue(w.lock("fire"));
        for (int i = 0; i < 10; i++) w.expose("k" + i, 1000 + i);
        List<String> r = w.recent();
        assertEquals("fire", r.get(0));
        assertEquals("k9", r.get(1));
        assertEquals(1 + AdaptationRules.RECENT, r.size(), "locked plus the 8 most recent");
        assertFalse(r.contains("k1"));
    }

    @Test void onlyFullAdaptationsCanBeLocked() {
        Wheel w = exposedFor("fire", 240);
        assertFalse(w.lock("fire"));
        assertFalse(w.lock("nothing"));
    }

    @Test void deathKeepsOnlyLocked() {
        Wheel w = exposedFor("fire", 480);
        w.lock("fire");
        w.expose("damage:minecraft:fall", 500);
        w.onDeath();
        assertEquals(4, w.notches("fire"));
        assertEquals(0, w.notches("damage:minecraft:fall"));
        assertNull(w.current());
    }
}
