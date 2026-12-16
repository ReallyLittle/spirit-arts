package dev.spiritarts.ability.doll;

import dev.spiritarts.ability.doll.DollRules.BodyPart;
import dev.spiritarts.ability.doll.DollRules.Outcome;
import dev.spiritarts.ability.doll.DollRules.PartEffect;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DollRulesTest {
    @Test void partEffectsMatchTheDesign() {
        assertEquals(new PartEffect(6f, 60, 100, 0f, 0, 0), DollRules.effect(BodyPart.HEAD));
        assertEquals(new PartEffect(9f, 0, 0, 0.25f, 0, 0), DollRules.effect(BodyPart.TORSO));
        assertEquals(new PartEffect(4f, 0, 0, 0f, 80, 0), DollRules.effect(BodyPart.ARM));
        assertEquals(new PartEffect(4f, 0, 0, 0f, 0, 60), DollRules.effect(BodyPart.LEG));
    }

    @Test void bloodStaysFreshThreeMinutes() {
        assertTrue(DollRules.fresh(0, 3599));
        assertFalse(DollRules.fresh(0, 3600));
        assertEquals(160, DollRules.PICK_TICKS);
    }

    @Test void checkReportsTheFirstProblem() {
        assertEquals(Outcome.OK, DollRules.check(true, true, true, true));
        assertEquals(Outcome.NO_NAIL, DollRules.check(false, false, false, false));
        assertEquals(Outcome.NO_PIECE, DollRules.check(true, false, false, false));
        assertEquals(Outcome.STALE, DollRules.check(true, true, false, false));
        assertEquals(Outcome.TARGET_GONE, DollRules.check(true, true, true, false));
    }
}
