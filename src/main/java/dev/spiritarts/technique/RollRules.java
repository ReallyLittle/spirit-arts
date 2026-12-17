package dev.spiritarts.technique;

import java.util.*;

/** Pure rules for the character roll: who can come up, how likely, and which one a random number lands on. */
public final class RollRules {
    private RollRules() {}

    public static final String DEFAULT_TIER = "uncommon";
    public static final int DEFAULT_WEIGHT = 20;

    /**
     * The rollable characters and their weights, in list order. Taken ones are left out when one-per-character is on;
     * if that leaves nothing, everyone is rollable again (a 7th player still gets a character).
     */
    public static Map<String, Integer> weights(List<String> all, Map<String, String> tiers, Map<String, Integer> tierWeights,
                                               Set<String> taken, boolean onePerCharacter) {
        Map<String, Integer> out = collect(all, tiers, tierWeights, onePerCharacter ? taken : Set.of());
        return out.isEmpty() ? collect(all, tiers, tierWeights, Set.of()) : out;
    }

    private static Map<String, Integer> collect(List<String> all, Map<String, String> tiers, Map<String, Integer> tierWeights, Set<String> skip) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String id : all) {
            if (skip.contains(id)) continue;
            int w = tierWeights.getOrDefault(tiers.getOrDefault(id, DEFAULT_TIER), DEFAULT_WEIGHT);
            if (w > 0) out.put(id, w);
        }
        return out;
    }

    /** @param roll a random number in [0, 1) */
    public static String pick(Map<String, Integer> weights, double roll) {
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        double target = roll * total, run = 0;
        String last = null;
        for (Map.Entry<String, Integer> e : weights.entrySet()) {
            run += e.getValue();
            last = e.getKey();
            if (target < run) return last;
        }
        return last;
    }

    /** The chance (0–100) that a roll lands on this character right now. */
    public static double percent(Map<String, Integer> weights, String id) {
        int total = weights.values().stream().mapToInt(Integer::intValue).sum();
        Integer w = weights.get(id);
        return total == 0 || w == null ? 0 : w * 100.0 / total;
    }
}
