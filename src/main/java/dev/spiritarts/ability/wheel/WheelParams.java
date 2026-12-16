package dev.spiritarts.ability.wheel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;
import dev.spiritarts.adapt.AdaptationRules;
import dev.spiritarts.data.UltimateCost;
import java.util.Map;

/** Params of Mahoraga's Wheel abilities. */
public final class WheelParams {
    private WheelParams() {}

    public record ForceTurn() {
        public static final MapCodec<ForceTurn> CODEC = MapCodec.unit(new ForceTurn());

        public static Map<String, String> placeholders(ForceTurn p) {
            return Map.of("window", NumberText.of(AdaptationRules.FORCE_WINDOW / 20.0));
        }
    }

    public record Strength(int durationTicks, int haste, int strength, float reach) {
        public static final MapCodec<Strength> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("duration_ticks", 600).forGetter(Strength::durationTicks),
                Codec.INT.optionalFieldOf("haste_level", 3).forGetter(Strength::haste),
                Codec.INT.optionalFieldOf("strength_level", 2).forGetter(Strength::strength),
                Codec.FLOAT.optionalFieldOf("extra_reach", 1f).forGetter(Strength::reach)
        ).apply(i, Strength::new));

        public static Map<String, String> placeholders(Strength p) {
            return Map.of("seconds", NumberText.of(p.durationTicks / 20.0), "early_seconds", NumberText.of(Math.round(p.durationTicks / 60.0)), "haste", NumberText.of(p.haste),
                    "strength", NumberText.of(p.strength), "reach", NumberText.of(p.reach));
        }
    }

    public record Sword(float range, float arcDegrees, float damage, float undeadMultiplier, int maxBlocks) {
        public static final MapCodec<Sword> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.FLOAT.optionalFieldOf("range", 4f).forGetter(Sword::range),
                Codec.FLOAT.optionalFieldOf("arc_degrees", 120f).forGetter(Sword::arcDegrees),
                Codec.FLOAT.optionalFieldOf("damage", 10f).forGetter(Sword::damage),
                Codec.FLOAT.optionalFieldOf("undead_multiplier", 2f).forGetter(Sword::undeadMultiplier),
                Codec.INT.optionalFieldOf("max_blocks", 96).forGetter(Sword::maxBlocks)
        ).apply(i, Sword::new));

        public static Map<String, String> placeholders(Sword p) {
            return Map.of("range", NumberText.of(p.range), "arc", NumberText.of(p.arcDegrees),
                    "damage", NumberText.of(p.damage), "early_damage", NumberText.of(p.damage * 0.25f), "undead", NumberText.of(p.undeadMultiplier));
        }
    }

    public record Manifestation(int durationTicks, float damageTaken, float seCostFraction, float backlashPctPerHp) implements UltimateCost {
        public static final MapCodec<Manifestation> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.INT.optionalFieldOf("duration_ticks", 600).forGetter(Manifestation::durationTicks),
                Codec.FLOAT.optionalFieldOf("damage_taken", 0.6f).forGetter(Manifestation::damageTaken),
                Codec.FLOAT.optionalFieldOf("se_cost_fraction", 0.8f).forGetter(Manifestation::seCostFraction),
                Codec.FLOAT.optionalFieldOf("backlash_pct_per_hp", 4f).forGetter(Manifestation::backlashPctPerHp)
        ).apply(i, Manifestation::new));

        public static Map<String, String> placeholders(Manifestation p) {
            return Map.of("seconds", NumberText.of(p.durationTicks / 20.0),
                    "early_seconds", NumberText.of(Math.round(p.durationTicks / 20.0 / 3)),
                    "early_less", NumberText.of(Math.round((1 - p.damageTaken) * 25)),
                    "less", NumberText.of(Math.round((1 - p.damageTaken) * 100)),
                    "percent", NumberText.of(p.seCostFraction * 100), "backlash", NumberText.of(p.backlashPctPerHp));
        }
    }
}
