package dev.spiritarts.technique;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RollRulesTest {
    static final List<String> ALL = List.of("a", "b", "c");
    static final Map<String, String> TIERS = Map.of("a", "common", "b", "uncommon", "c", "rare");
    static final Map<String, Integer> WEIGHTS = Map.of("common", 40, "uncommon", 20, "rare", 7);

    @Test
    void takenCharactersCantBeRolled() {
        Map<String, Integer> w = RollRules.weights(ALL, TIERS, WEIGHTS, Set.of("a"), true);
        assertEquals(Map.of("b", 20, "c", 7), w);
    }

    @Test
    void sharingAllowedWhenOnePerCharacterIsOff() {
        assertEquals(3, RollRules.weights(ALL, TIERS, WEIGHTS, Set.of("a", "b"), false).size());
    }

    @Test
    void everythingTakenFallsBackToAll() {
        assertEquals(3, RollRules.weights(ALL, TIERS, WEIGHTS, Set.of("a", "b", "c"), true).size());
    }

    @Test
    void unknownTierCountsAsUncommon() {
        assertEquals(20, RollRules.weights(List.of("x"), Map.of(), WEIGHTS, Set.of(), true).get("x"));
    }

    @Test
    void pickWalksTheWeights() {
        Map<String, Integer> w = new java.util.LinkedHashMap<>();
        w.put("a", 40); w.put("b", 20); w.put("c", 7);
        assertEquals("a", RollRules.pick(w, 0.0));
        assertEquals("a", RollRules.pick(w, 39.9 / 67));
        assertEquals("b", RollRules.pick(w, 41.0 / 67));
        assertEquals("c", RollRules.pick(w, 0.999));
    }

    @Test
    void oddsArePercentOfTheFreePool() {
        assertEquals(40 * 100.0 / 67, RollRules.percent(Map.of("a", 40, "b", 20, "c", 7), "a"), 1e-9);
        assertEquals(0, RollRules.percent(Map.of("b", 20), "a"));
    }
}
