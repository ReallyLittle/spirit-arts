package dev.spiritarts.adapt;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/** Mahoraga's wheel: what counts as the same thing, how fast it turns, what each notch is worth. Pure rules. */
public final class AdaptationRules {
    private AdaptationRules() {}

    /** One notch per 6 s of exposure (1.5 s during Full Manifestation). */
    public static final int INTERVAL = 120;
    public static final int FAST_INTERVAL = 30;
    /** A key counts as active this long after it last affected you. */
    public static final int EXPOSURE_WINDOW = 100;
    /** Force a Turn picks the latest key that affected you within this window. */
    public static final int FORCE_WINDOW = 200;
    public static final int FULL = 4;
    public static final int RECENT = 8;
    public static final String INFINITY = "infinity";

    private static final Set<String> FIRE = Set.of("minecraft:in_fire", "minecraft:on_fire", "minecraft:lava",
            "minecraft:hot_floor", "minecraft:campfire");
    private static final Set<String> EXPLOSION = Set.of("minecraft:explosion", "minecraft:player_explosion");

    public static String damageKey(String typeId, @Nullable String attackerType, boolean melee) {
        if (FIRE.contains(typeId)) return "fire";
        if (EXPLOSION.contains(typeId)) return "explosion";
        if (melee && attackerType != null) return "mob:" + attackerType;
        return "damage:" + typeId;
    }

    public static String effectKey(String effectId) { return "effect:" + effectId; }

    public static String abilityKey(String abilityId) { return "ability:" + abilityId; }

    public static float multiplier(int notches) { return Math.max(0f, 1f - 0.25f * notches); }

    public static final class Entry {
        int notches;
        int progress;
        long lastExposed = Long.MIN_VALUE / 2;
        boolean locked;

        public int notches() { return notches; }
        public boolean locked() { return locked; }
    }

    /** One player's wheel. Mutable; the server owns it. */
    public static final class Wheel {
        private final Map<String, Entry> entries = new LinkedHashMap<>();
        @Nullable private String current;
        private int turns;

        public void expose(String key, long now) {
            Entry e = entries.computeIfAbsent(key, k -> new Entry());
            e.lastExposed = now;
            if (e.notches < FULL) current = key;
            trim();
        }

        /** Advances the key being adapted to. @return true if the wheel turned a notch this tick */
        public boolean tick(long now, int interval) {
            if (current == null) return false;
            Entry e = entries.get(current);
            if (e == null || e.notches >= FULL || now - e.lastExposed > EXPOSURE_WINDOW) return false;
            if (++e.progress < interval) return false;
            notch(e);
            return true;
        }

        /** Force a Turn: one notch now on the latest key that affected you recently. */
        public boolean force(long now) {
            String best = null;
            long bestAt = Long.MIN_VALUE;
            for (Map.Entry<String, Entry> m : entries.entrySet()) {
                Entry e = m.getValue();
                if (e.notches < FULL && now - e.lastExposed <= FORCE_WINDOW && e.lastExposed > bestAt) {
                    best = m.getKey();
                    bestAt = e.lastExposed;
                }
            }
            if (best == null) return false;
            current = best;
            notch(entries.get(best));
            return true;
        }

        private void notch(Entry e) {
            e.notches++;
            e.progress = 0;
            turns++;
        }

        public int notches(String key) {
            Entry e = entries.get(key);
            return e == null ? 0 : e.notches;
        }

        public boolean locked(String key) {
            Entry e = entries.get(key);
            return e != null && e.locked;
        }

        @Nullable public String current() { return current; }

        /** Total notches ever turned: the wheel's angle is this × 45°. */
        public int turns() { return turns; }

        /** Locked keys first, then the most recently felt, at most {@link #RECENT} unlocked. */
        public List<String> recent() {
            List<String> locked = new ArrayList<>(), others = new ArrayList<>();
            for (Map.Entry<String, Entry> m : entries.entrySet()) (m.getValue().locked ? locked : others).add(m.getKey());
            others.sort(Comparator.comparingLong((String k) -> entries.get(k).lastExposed).reversed());
            List<String> out = new ArrayList<>(locked);
            out.addAll(others.subList(0, Math.min(RECENT, others.size())));
            return out;
        }

        public boolean lock(String key) {
            Entry e = entries.get(key);
            if (e == null || e.locked || e.notches < FULL) return false;
            e.locked = true;
            return true;
        }

        public void onDeath() {
            entries.values().removeIf(e -> !e.locked);
            current = null;
        }

        /** Forget the oldest unlocked keys beyond the list size. */
        private void trim() {
            List<String> keep = recent();
            entries.keySet().removeIf(k -> !keep.contains(k));
        }

        // ---- persistence ----
        public Map<String, Entry> entries() { return entries; }

        public void restore(String key, int notches, boolean locked) {
            Entry e = entries.computeIfAbsent(key, k -> new Entry());
            e.notches = Math.max(0, Math.min(FULL, notches));
            e.locked = locked;
        }

        public void setTurns(int t) { turns = Math.max(0, t); }
    }
}
