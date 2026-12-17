package dev.spiritarts.ability.soul;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SoulRulesTest {
    @Test void onlyWeakerNonBossMobsCanBeGrabbed() {
        assertEquals(SoulRules.Grab.OK, SoulRules.grab(false, 20f, 40f));
        assertEquals(SoulRules.Grab.OK, SoulRules.grab(false, 40f, 40f));
        assertEquals(SoulRules.Grab.TOO_STRONG, SoulRules.grab(false, 41f, 40f));
        assertEquals(SoulRules.Grab.BOSS, SoulRules.grab(true, 10f, 40f));
    }

    @Test void reshapeTurnsHarmlessAnimalsIntoFighters() {
        assertEquals(Optional.of("minecraft:piglin_brute"), SoulRules.reshapeInto("minecraft:pig"));
        assertEquals(Optional.of("minecraft:ravager"), SoulRules.reshapeInto("minecraft:cow"));
        assertEquals(Optional.of("minecraft:vindicator"), SoulRules.reshapeInto("minecraft:sheep"));
        assertEquals(Optional.of("minecraft:vex"), SoulRules.reshapeInto("minecraft:chicken"));
        assertEquals(Optional.of("spiritarts:transfigured_human"), SoulRules.reshapeInto("minecraft:villager"));
        assertEquals(Optional.empty(), SoulRules.reshapeInto("minecraft:zombie"));
    }

    @Test void aNewAllyPastTheCapCrumblesTheOldest() {
        assertEquals(0, SoulRules.toCrumble(0, 3));
        assertEquals(0, SoulRules.toCrumble(2, 3));
        assertEquals(1, SoulRules.toCrumble(3, 3));
        assertEquals(2, SoulRules.toCrumble(4, 3));
    }

    @Test void soulDamageLandsOncePerInterval() {
        assertFalse(SoulRules.soulDamageDue(0, 20));
        assertFalse(SoulRules.soulDamageDue(19, 20));
        assertTrue(SoulRules.soulDamageDue(20, 20));
        assertTrue(SoulRules.soulDamageDue(40, 20));
    }

    @Test void maxHealthShrinksWithTimeInsideDownToAFloor() {
        assertEquals(0f, SoulRules.maxHealthLost(39, 40, 20f, 6f));
        assertEquals(2f, SoulRules.maxHealthLost(40, 40, 20f, 6f));
        assertEquals(10f, SoulRules.maxHealthLost(200, 40, 20f, 6f));
        assertEquals(14f, SoulRules.maxHealthLost(10_000, 40, 20f, 6f)); // never below 3 hearts
        assertEquals(0f, SoulRules.maxHealthLost(10_000, 40, 4f, 6f));   // already under the floor: nothing taken
    }

    @Test void lostHealthReturnsAMinuteAfterTheLastHit() {
        assertFalse(SoulRules.restoreDue(1000, 1000, 1200));
        assertFalse(SoulRules.restoreDue(2199, 1000, 1200));
        assertTrue(SoulRules.restoreDue(2200, 1000, 1200));
    }

    @Test void theMostSpecificHeadWins() {
        assertEquals("minecraft/villager/plains/farmer",
                SoulRules.mostSpecific(List.of("minecraft/villager/plains", "minecraft/villager/plains/farmer")).orElseThrow());
        assertTrue(SoulRules.mostSpecific(List.of()).isEmpty());
    }

    @Test void oneButtonGrabsWhatYouTouchElseReleasesAHead() {
        assertEquals(SoulRules.Touch.GRAB, SoulRules.touch(true, true));
        assertEquals(SoulRules.Touch.GRAB, SoulRules.touch(true, false));
        assertEquals(SoulRules.Touch.RELEASE, SoulRules.touch(false, true));
        assertEquals(SoulRules.Touch.NOTHING, SoulRules.touch(false, false));
    }

    @Test void sneakingShrinksOtherwiseGrows() {
        assertEquals(SoulRules.Shape.SMALL, SoulRules.shape(true));
        assertEquals(SoulRules.Shape.BIG, SoulRules.shape(false));
    }

    @Test void aBadlyHurtPlayerIsKilledByTheTouchOthersAreTwisted() {
        assertTrue(SoulRules.touchKills(6f, 6f));
        assertTrue(SoulRules.touchKills(1f, 6f));
        assertFalse(SoulRules.touchKills(6.5f, 6f));
        assertFalse(SoulRules.touchKills(20f, 6f));
    }

    @Test void villagersPanicNearMahitoOrHisHumans() {
        assertTrue(SoulRules.scared(9.9 * 9.9, 10));
        assertFalse(SoulRules.scared(10.1 * 10.1, 10));
    }
}
