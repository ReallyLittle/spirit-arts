package dev.spiritarts.ability.jackpot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record PachinkoRicochetParams(double range, double bounceRange, int maxTargets, float damage) {
    public static final MapCodec<PachinkoRicochetParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.DOUBLE.optionalFieldOf("range", 12.0).forGetter(PachinkoRicochetParams::range),
            Codec.DOUBLE.optionalFieldOf("bounce_range", 8.0).forGetter(PachinkoRicochetParams::bounceRange),
            Codec.INT.optionalFieldOf("max_targets", 3).forGetter(PachinkoRicochetParams::maxTargets),
            Codec.FLOAT.optionalFieldOf("damage", 4f).forGetter(PachinkoRicochetParams::damage)
    ).apply(i, PachinkoRicochetParams::new));

    public static Map<String, String> placeholders(PachinkoRicochetParams p) {
        return Map.of("range", NumberText.of(p.range), "bounce", NumberText.of(p.bounceRange),
                "targets", NumberText.of(p.maxTargets), "damage", NumberText.of(p.damage));
    }
}
