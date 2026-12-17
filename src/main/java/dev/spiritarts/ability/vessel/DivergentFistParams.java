package dev.spiritarts.ability.vessel;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.spiritarts.ability.NumberText;

import java.util.Map;

public record DivergentFistParams(double range, float damage, int echoDelayTicks, float echoFraction) {
    public static final MapCodec<DivergentFistParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.doubleRange(1, 8).optionalFieldOf("range", 3.5).forGetter(DivergentFistParams::range),
            Codec.floatRange(0, 100).optionalFieldOf("damage", 6f).forGetter(DivergentFistParams::damage),
            Codec.intRange(1, 40).optionalFieldOf("echo_delay_ticks", 8).forGetter(DivergentFistParams::echoDelayTicks),
            Codec.floatRange(0, 4).optionalFieldOf("echo_fraction", 0.7f).forGetter(DivergentFistParams::echoFraction)
    ).apply(i, DivergentFistParams::new));

    public static Map<String, String> placeholders(DivergentFistParams p) {
        return Map.of("range", NumberText.of(p.range), "damage", NumberText.of(p.damage),
                "echo", NumberText.of(p.damage * p.echoFraction), "delay", NumberText.of(p.echoDelayTicks / 20.0));
    }
}
