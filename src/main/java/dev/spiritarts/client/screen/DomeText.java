package dev.spiritarts.client.screen;

import dev.spiritarts.ability.NumberText;
import dev.spiritarts.dome.Linger;
import dev.spiritarts.network.ClientInfo;

import java.util.HashMap;
import java.util.Map;

/** Placeholder values for a dome's screen text, so every number shown comes from the data. */
public final class DomeText {
    private DomeText() {}

    public static Map<String, String> values(ClientInfo.Dome d, int burnoutTicks, String key) {
        Map<String, String> v = new HashMap<>();
        v.put("percent", NumberText.of(d.seCostFraction() * 100));
        v.put("radius", NumberText.of(d.radius()));
        v.put("seconds", duration(d.maxDurationTicks()));
        v.put("windup", NumberText.of(d.windupTicks() / 20.0));
        v.put("wall", NumberText.of(d.wallHp()));
        v.put("backlash", NumberText.of(d.backlashPctPerHp()));
        v.put("linger", duration(Linger.MAX_TICKS));
        // Sensory Void repairs itself: half the usual burnout (SensoryVoidBehavior.burnoutTicks).
        boolean halved = d.id().getPath().equals("sensory_void");
        v.put("burnout", duration(halved ? burnoutTicks / 2 : burnoutTicks));
        v.put("key", key);
        return v;
    }

    /** "30 s" under a minute, "2.5 min" from a minute up. */
    public static String duration(int ticks) {
        double s = ticks / 20.0;
        return s < 60 ? NumberText.of(s) + " s" : NumberText.of(s / 60.0) + " min";
    }
}
