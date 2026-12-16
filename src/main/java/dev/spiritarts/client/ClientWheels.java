package dev.spiritarts.client;

import dev.spiritarts.network.WheelPayload;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;

/** Every visible player's Mahoraga wheel: whether it shows, and its eased angle (one handle = 45° per notch). */
public final class ClientWheels {
    private ClientWheels() {}

    /** Ticks a 45° turn takes. */
    private static final float TURN_TICKS = 10f;

    private static final class State {
        boolean adapting;
        int turns;
        float fromTurns;
        long changedAt;
        long seenAt;
    }

    private static final Map<Integer, State> WHEELS = new HashMap<>();

    public static void accept(WheelPayload p) {
        long now = now();
        if (!p.active()) { WHEELS.remove(p.entityId()); return; }
        State s = WHEELS.get(p.entityId());
        if (s == null) {
            s = new State();
            s.turns = p.turns();
            s.fromTurns = p.turns();
            WHEELS.put(p.entityId(), s);
        } else if (s.turns != p.turns()) {
            s.fromTurns = shownTurns(s, now, 0);
            s.turns = p.turns();
            s.changedAt = now;
        }
        s.adapting = p.adapting();
        s.seenAt = now;
    }

    /** Degrees to spin the wheel for this player, or NaN if they have no wheel. */
    public static float angle(int entityId, float tickDelta) {
        State s = WHEELS.get(entityId);
        if (s == null) return Float.NaN;
        long now = now();
        if (now - s.seenAt > 60) { WHEELS.remove(entityId); return Float.NaN; }
        return shownTurns(s, now, tickDelta) * 45f;
    }

    public static boolean adapting(int entityId) {
        State s = WHEELS.get(entityId);
        return s != null && s.adapting;
    }

    private static float shownTurns(State s, long now, float tickDelta) {
        float t = Math.min(1f, (now - s.changedAt + tickDelta) / TURN_TICKS);
        float eased = 1f - (1f - t) * (1f - t) * (1f - t); // ease-out: a heavy clunk into place
        return s.fromTurns + (s.turns - s.fromTurns) * eased;
    }

    private static long now() {
        MinecraftClient c = MinecraftClient.getInstance();
        return c.world == null ? 0 : c.world.getTime();
    }

    public static void clear() { WHEELS.clear(); }
}
