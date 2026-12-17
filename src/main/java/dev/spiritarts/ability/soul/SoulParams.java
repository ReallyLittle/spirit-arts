package dev.spiritarts.ability.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

/** Params for Idle Transfiguration's abilities (all tunable in data). */
public final class SoulParams {
    private SoulParams() {}

    /** @param maxHealth strongest mob (max health) that can be grabbed; @param twistTicks how long a twisted limb lasts */
    public record SoulGrab(double range, float maxHealth, int twistTicks) {
        public static final MapCodec<SoulGrab> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.doubleRange(1, 8).optionalFieldOf("range", 3.0).forGetter(SoulGrab::range),
                Codec.floatRange(1, 1024).optionalFieldOf("max_health", 40f).forGetter(SoulGrab::maxHealth),
                Codec.intRange(0, 1200).optionalFieldOf("twist_ticks", 80).forGetter(SoulGrab::twistTicks)
        ).apply(i, SoulGrab::new));

        public static Map<String, String> placeholders(SoulGrab p) {
            return Map.of("range", NumberText.of(p.range), "hearts", NumberText.of(p.maxHealth / 2),
                    "twist", NumberText.of(p.twistTicks / 20.0));
        }
    }

    /** Shared by Release and Reshape: how long an ally lasts and how many can be out at once. */
    public record Allied(double range, int lifetimeTicks, int cap) {
        public static final MapCodec<Allied> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.doubleRange(1, 8).optionalFieldOf("range", 3.0).forGetter(Allied::range),
                Codec.intRange(20, 72000).optionalFieldOf("lifetime_ticks", 1200).forGetter(Allied::lifetimeTicks),
                Codec.intRange(1, 20).optionalFieldOf("cap", 3).forGetter(Allied::cap)
        ).apply(i, Allied::new));

        public static Map<String, String> placeholders(Allied p) {
            return Map.of("range", NumberText.of(p.range), "seconds", NumberText.of(p.lifetimeTicks / 20.0),
                    "cap", NumberText.of(p.cap));
        }
    }
}
