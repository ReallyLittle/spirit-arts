package dev.spiritarts.ability.soul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

/** Params for Idle Transfiguration's abilities (all tunable in data). */
public final class SoulParams {
    private SoulParams() {}

    /**
     * Soul Grab and Release share one slot.
     * @param maxHealth strongest mob (max health) that can be grabbed; @param twistTicks how long a twisted limb lasts
     */
    public record SoulGrab(double range, float maxHealth, int twistTicks, float killHealth, double releaseRange, int lifetimeTicks, int cap) {
        public static final MapCodec<SoulGrab> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.doubleRange(1, 8).optionalFieldOf("range", 3.0).forGetter(SoulGrab::range),
                Codec.floatRange(1, 1024).optionalFieldOf("max_health", 40f).forGetter(SoulGrab::maxHealth),
                Codec.intRange(0, 1200).optionalFieldOf("twist_ticks", 80).forGetter(SoulGrab::twistTicks),
                Codec.floatRange(0, 1024).optionalFieldOf("kill_health", 6f).forGetter(SoulGrab::killHealth),
                Codec.doubleRange(1, 8).optionalFieldOf("release_range", 5.0).forGetter(SoulGrab::releaseRange),
                Codec.intRange(20, 72000).optionalFieldOf("lifetime_ticks", 1200).forGetter(SoulGrab::lifetimeTicks),
                Codec.intRange(1, 20).optionalFieldOf("cap", 3).forGetter(SoulGrab::cap)
        ).apply(i, SoulGrab::new));

        public static Map<String, String> placeholders(SoulGrab p) {
            return Map.of("range", NumberText.of(p.range), "hearts", NumberText.of(p.maxHealth / 2),
                    "twist", NumberText.of(p.twistTicks / 20.0), "release_range", NumberText.of(p.releaseRange),
                    "seconds", NumberText.of(p.lifetimeTicks / 20.0), "cap", NumberText.of(p.cap),
                    "kill_hearts", NumberText.of(p.killHealth / 2));
        }
    }

    /** Self-Transfiguration's two forms: size, and how damage, speed and reach change (as fractions / blocks). */
    public record Shape(float bigScale, float bigDamage, float bigSpeed, float bigReach,
                        float smallScale, float smallDamage, float smallSpeed, float smallReach) {
        public static final MapCodec<Shape> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.floatRange(1, 4).optionalFieldOf("big_scale", 1.5f).forGetter(Shape::bigScale),
                Codec.floatRange(-1, 4).optionalFieldOf("big_damage", 0.4f).forGetter(Shape::bigDamage),
                Codec.floatRange(-1, 4).optionalFieldOf("big_speed", -0.15f).forGetter(Shape::bigSpeed),
                Codec.floatRange(-4, 4).optionalFieldOf("big_reach", 1f).forGetter(Shape::bigReach),
                Codec.floatRange(0.1f, 1).optionalFieldOf("small_scale", 0.5f).forGetter(Shape::smallScale),
                Codec.floatRange(-1, 4).optionalFieldOf("small_damage", -0.4f).forGetter(Shape::smallDamage),
                Codec.floatRange(-1, 4).optionalFieldOf("small_speed", 0.25f).forGetter(Shape::smallSpeed),
                Codec.floatRange(-4, 4).optionalFieldOf("small_reach", -1f).forGetter(Shape::smallReach)
        ).apply(i, Shape::new));

        public static Map<String, String> placeholders(Shape p) {
            return Map.of("big_scale", NumberText.of(p.bigScale), "big_damage", NumberText.of(p.bigDamage * 100),
                    "big_speed", NumberText.of(-p.bigSpeed * 100), "small_scale", NumberText.of(p.smallScale),
                    "small_damage", NumberText.of(-p.smallDamage * 100), "small_speed", NumberText.of(p.smallSpeed * 100));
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
